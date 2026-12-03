package com.example.demo.Controller.thanhtoanonline;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
public class VNPayService {
    private final String merchant;
    private final String secret;
    private final String payUrl;
    private final String returnUrl;

    public VNPayService(@Value("${vnpay.tmn-code:}") String merchant, @Value("${vnpay.hash-secret:}") String secret,
                        @Value("${vnpay.pay-url:}") String payUrl, @Value("${vnpay.return-url:}") String returnUrl) {
        this.merchant = merchant == null ? "" : merchant.trim();
        this.secret = secret == null ? "" : secret.trim();
        this.payUrl = payUrl == null ? "" : payUrl.trim();
        this.returnUrl = returnUrl == null ? "" : returnUrl.trim();
    }

    public String createOrder(int orderId, BigDecimal amount, String ip) {
        return createOrder(orderId, amount, ip, null);
    }

    public String createOrder(int orderId, BigDecimal amount, String ip, String requestReturnUrl) {
        String effectiveReturnUrl = resolveReturnUrl(requestReturnUrl);
        if (secret.isBlank() || merchant.isBlank() || payUrl.isBlank() || effectiveReturnUrl.isBlank())
            throw new IllegalArgumentException("Chưa cấu hình cổng thanh toán.");
        if (amount.signum() <= 0) throw new IllegalArgumentException("Vui lòng chọn COD cho đơn hàng 0 đồng.");
        Map<String, String> fields = new TreeMap<>();
        fields.put("vnp_Version", "2.1.0");
        fields.put("vnp_Command", "pay");
        fields.put("vnp_TmnCode", merchant);
        fields.put("vnp_Amount", amount.movePointRight(2).toBigIntegerExact().toString());
        fields.put("vnp_CurrCode", "VND");
        fields.put("vnp_TxnRef", "PANDA" + orderId);
        fields.put("vnp_OrderInfo", "Thanh toan don hang " + orderId);
        fields.put("vnp_OrderType", "other");
        fields.put("vnp_Locale", "vn");
        fields.put("vnp_ReturnUrl", effectiveReturnUrl);
        fields.put("vnp_IpAddr", normalizeIpv4(ip));
        ZonedDateTime now = ZonedDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        DateTimeFormatter format = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
        fields.put("vnp_CreateDate", format.format(now));
        fields.put("vnp_ExpireDate", format.format(now.plusMinutes(15)));
        String query = canonical(fields);
        return payUrl + "?" + query + "&vnp_SecureHash=" + VnpayConfig.hmacSHA512(secret, query);
    }

    public boolean isVerified(HttpServletRequest request) {
        if (secret.isBlank() || merchant.isBlank() || !merchant.equals(request.getParameter("vnp_TmnCode"))) return false;
        Map<String, String> fields = new TreeMap<>();
        for (var entry : request.getParameterMap().entrySet()) {
            String name = entry.getKey();
            if (!name.startsWith("vnp_")) continue;
            if (entry.getValue().length != 1) return false;
            if (!name.equals("vnp_SecureHash") && !name.equals("vnp_SecureHashType"))
                fields.put(name, entry.getValue()[0]);
        }
        String signature = request.getParameter("vnp_SecureHash");
        if (signature == null || signature.length() != 128) return false;
        try {
            return MessageDigest.isEqual(HexFormat.of().parseHex(signature),
                    HexFormat.of().parseHex(VnpayConfig.hmacSHA512(secret, canonical(fields))));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private String resolveReturnUrl(String requestReturnUrl) {
        if (requestReturnUrl != null && !requestReturnUrl.isBlank()
                && (returnUrl.isBlank() || returnUrl.contains("localhost") || returnUrl.contains("127.0.0.1"))
                && !requestReturnUrl.contains("localhost") && !requestReturnUrl.contains("127.0.0.1")) {
            return requestReturnUrl.trim();
        }
        return returnUrl;
    }

    private static String normalizeIpv4(String ip) {
        if (ip == null || ip.isBlank()) return "127.0.0.1";
        String candidate = ip.split(",")[0].trim();
        if (candidate.contains(":")) return "127.0.0.1";
        return candidate;
    }

    private static String canonical(Map<String, String> fields) {
        return fields.entrySet().stream().filter(e -> !e.getValue().isEmpty())
                .map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8) + "=" +
                        URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
    }
}
