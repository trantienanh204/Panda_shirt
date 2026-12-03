package com.example.demo.Controller.thanhtoanonline;

import com.example.demo.service.CheckoutService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.security.Principal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Controller
@RequestMapping("/api")
@RequiredArgsConstructor
public class VnpayController {
    private static final DateTimeFormatter VNP_DATE = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final VNPayService gateway;
    private final CheckoutService checkout;

    @PostMapping("/submitOrder")
    public String submitOrder(@RequestParam List<Integer> selectedItems, @RequestParam String paymentMethod,
                              @RequestParam(defaultValue = "") String voucherCode, @RequestParam(defaultValue = "") String note,
                              Principal principal, HttpServletRequest request, RedirectAttributes flash) {
        try {
            String destination = checkout.place(principal.getName(), selectedItems, paymentMethod, voucherCode, note,
                    clientIp(request), buildReturnUrl(request));
            if ("COD".equals(paymentMethod)) flash.addFlashAttribute("successMessage", "Đặt hàng thành công.");
            return "redirect:" + destination;
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("message", ex.getMessage());
            return "redirect:/panda/giohang";
        }
    }

    @GetMapping("/vnpay-ipn")
    @ResponseBody
    public Map<String, String> ipn(HttpServletRequest request) {
        if (!gateway.isVerified(request)) return Map.of("RspCode", "97", "Message", "Invalid signature");
        Integer orderId = resolveOrderId(request.getParameter("vnp_TxnRef"));
        String result = orderId == null ? "01" : checkout.confirm(
                orderId,
                request.getParameter("vnp_Amount"),
                request.getParameter("vnp_ResponseCode"),
                request.getParameter("vnp_TransactionStatus")
        );
        return Map.of("RspCode", result, "Message", switch (result) {
            case "00" -> "Confirm success";
            case "01" -> "Order not found";
            case "02" -> "Already confirmed";
            case "04" -> "Invalid amount";
            default -> "Pending confirmation";
        });
    }

    @GetMapping("/vnpay-payment")
    public String paymentReturn(HttpServletRequest request, Model model) {
        boolean verified = gateway.isVerified(request);
        String txnRef = request.getParameter("vnp_TxnRef");
        String amount = request.getParameter("vnp_Amount");
        String responseCode = request.getParameter("vnp_ResponseCode");
        String txStatus = request.getParameter("vnp_TransactionStatus");
        String transactionNo = request.getParameter("vnp_TransactionNo");
        String bankCode = request.getParameter("vnp_BankCode");
        String payDate = request.getParameter("vnp_PayDate");

        String confirmResult = "97";
        if (verified) {
            Integer orderId = resolveOrderId(txnRef);
            confirmResult = orderId == null ? "01" : checkout.confirm(orderId, amount, responseCode, txStatus);
        }

        boolean paid = verified
                && "00".equals(responseCode)
                && "00".equals(txStatus)
                && ("00".equals(confirmResult) || "02".equals(confirmResult));

        model.addAttribute("success", paid);
        model.addAttribute("orderRef", txnRef != null ? txnRef : "—");
        model.addAttribute("transactionNo", transactionNo != null && !transactionNo.isBlank() ? transactionNo : "—");
        model.addAttribute("bankCode", bankCode != null && !bankCode.isBlank() ? bankCode : "VNPAY");
        model.addAttribute("formattedAmount", formatVnpAmount(amount));
        model.addAttribute("formattedPayDate", formatPayDate(payDate));
        model.addAttribute("responseCode", responseCode != null ? responseCode : "97");
        model.addAttribute("message", resolveMessage(verified, confirmResult, responseCode));
        return "vnpay_return";
    }

    private static Integer resolveOrderId(String ref) {
        if (ref == null || !ref.matches("PANDA[1-9][0-9]{0,9}")) return null;
        try {
            return Integer.parseInt(ref.substring(5));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String buildReturnUrl(HttpServletRequest request) {
        String scheme = request.getScheme();
        String host = request.getServerName();
        int port = request.getServerPort();
        boolean defaultPort = ("http".equalsIgnoreCase(scheme) && port == 80)
                || ("https".equalsIgnoreCase(scheme) && port == 443);
        return scheme + "://" + host + (defaultPort ? "" : ":" + port) + request.getContextPath() + "/api/vnpay-payment";
    }

    private static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) return forwarded;
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) return realIp;
        return request.getRemoteAddr();
    }

    private static String formatVnpAmount(String rawAmount) {
        if (rawAmount == null || !rawAmount.matches("[0-9]+")) return "—";
        try {
            BigDecimal vnd = new BigDecimal(rawAmount).movePointLeft(2);
            NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));
            return nf.format(vnd) + "₫";
        } catch (NumberFormatException ex) {
            return "—";
        }
    }

    private static String formatPayDate(String rawDate) {
        if (rawDate == null || rawDate.isBlank()) return "—";
        try {
            return LocalDateTime.parse(rawDate, VNP_DATE).format(DISPLAY_DATE);
        } catch (DateTimeParseException ex) {
            return rawDate;
        }
    }

    private static String resolveMessage(boolean verified, String confirmResult, String responseCode) {
        if (!verified) return "Chữ ký giao dịch không hợp lệ. Vui lòng kiểm tra lại đơn hàng.";
        if ("04".equals(confirmResult)) return "Số tiền thanh toán không khớp với đơn hàng.";
        if ("01".equals(confirmResult)) return "Không tìm thấy đơn hàng tương ứng.";
        if (responseCode == null) return "Không nhận được mã phản hồi từ VNPAY.";
        return switch (responseCode) {
            case "00" -> "Thanh toán thành công! Đơn hàng của bạn đã được chuyển sang trạng thái chờ duyệt.";
            case "07" -> "Giao dịch bị nghi ngờ gian lận. Vui lòng liên hệ hỗ trợ.";
            case "09" -> "Thẻ/Tài khoản chưa đăng ký dịch vụ Internet Banking.";
            case "10" -> "Xác thực thông tin thẻ/tài khoản quá số lần cho phép.";
            case "11" -> "Đã hết thời gian chờ thanh toán. Vui lòng đặt lại đơn hàng.";
            case "12" -> "Thẻ/Tài khoản của bạn đang bị khóa.";
            case "13" -> "Sai mật khẩu xác thực giao dịch (OTP).";
            case "24" -> "Bạn đã hủy giao dịch thanh toán.";
            case "51" -> "Tài khoản không đủ số dư để thực hiện giao dịch.";
            case "65" -> "Tài khoản đã vượt quá hạn mức giao dịch trong ngày.";
            case "75" -> "Ngân hàng thanh toán đang bảo trì.";
            case "79" -> "Nhập sai mật khẩu thanh toán quá số lần quy định.";
            default -> "Thanh toán không thành công (mã lỗi: " + responseCode + ").";
        };
    }
}
