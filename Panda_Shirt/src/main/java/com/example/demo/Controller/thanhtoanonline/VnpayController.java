package com.example.demo.Controller.thanhtoanonline;

import com.example.demo.service.CheckoutService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/api")
@RequiredArgsConstructor
public class VnpayController {
    private final VNPayService gateway;
    private final CheckoutService checkout;

    @PostMapping("/submitOrder")
    public String submitOrder(@RequestParam List<Integer> selectedItems, @RequestParam String paymentMethod,
                              @RequestParam(defaultValue = "") String voucherCode, @RequestParam(defaultValue = "") String note,
                              Principal principal, HttpServletRequest request, RedirectAttributes flash) {
        try {
            String destination = checkout.place(principal.getName(), selectedItems, paymentMethod, voucherCode, note, request.getRemoteAddr());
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
        String ref = request.getParameter("vnp_TxnRef");
        String result = "01";
        if (ref != null && ref.matches("PANDA[1-9][0-9]{0,9}")) {
            try {
                int id = Integer.parseInt(ref.substring(5));
                result = checkout.confirm(id, request.getParameter("vnp_Amount"), request.getParameter("vnp_ResponseCode"),
                        request.getParameter("vnp_TransactionStatus"));
            } catch (NumberFormatException ex) {
                result = "01";
            }
        }
        return Map.of("RspCode", result, "Message", switch (result) {
            case "00" -> "Confirm success";
            case "01" -> "Order not found";
            case "02" -> "Already confirmed";
            case "04" -> "Invalid amount";
            default -> "Pending confirmation";
        });
    }

    @GetMapping("/vnpay-payment")
    public String paymentReturn(HttpServletRequest request, RedirectAttributes flash) {
        if (gateway.isVerified(request) && "00".equals(request.getParameter("vnp_ResponseCode"))
                && "00".equals(request.getParameter("vnp_TransactionStatus"))) {
            flash.addFlashAttribute("successMessage", "VNPAY đã tiếp nhận thanh toán. Bạn có thể theo dõi xác nhận trong đơn hàng.");
        } else {
            flash.addFlashAttribute("errorMessage", "Chưa xác nhận được thanh toán. Vui lòng kiểm tra trạng thái đơn hàng.");
        }
        return "redirect:/panda/trangchu";
    }
}
