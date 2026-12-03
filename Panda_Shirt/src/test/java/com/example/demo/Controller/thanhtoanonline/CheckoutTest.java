package com.example.demo.Controller.thanhtoanonline;

import com.example.demo.entity.Voucher;
import com.example.demo.service.GioHangService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import static org.junit.jupiter.api.Assertions.*;

class CheckoutTest {
    private final VNPayService gateway = new VNPayService("merchant", "test-key", "https://example.invalid/pay", "https://example.invalid/result");

    @Test
    void verifiesSignedFieldsAndMerchant() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        Map<String,String> fields = Map.of("vnp_TmnCode", "merchant", "vnp_OrderInfo", "Don hang 17",
                "vnp_Amount", "12000000", "vnp_TxnRef", "PANDA17");
        fields.forEach(request::addParameter);
        assertFalse(gateway.isVerified(request));
        request.addParameter("vnp_SecureHash", VnpayConfig.hmacSHA512("test-key",
                "vnp_Amount=12000000&vnp_OrderInfo=Don+hang+17&vnp_TmnCode=merchant&vnp_TxnRef=PANDA17"));
        assertTrue(gateway.isVerified(request));
        request.setParameter("vnp_Amount", "12000100");
        assertFalse(gateway.isVerified(request));
    }

    @Test
    void checksVoucherDatesThresholdQuantityAndAudience() {
        LocalDate today = LocalDate.now();
        Voucher voucher = new Voucher();
        voucher.setNgaybatdau(today);
        voucher.setNgayketthuc(today);
        voucher.setLoai(true);
        voucher.setLoaikhachhang(true);
        voucher.setTrangThai(1);
        voucher.setMucGiam("25");
        voucher.setDieuKien("100000");
        voucher.setSoLuong("1");
        BigDecimal total = new BigDecimal("100000");
        assertTrue(GioHangService.eligible(voucher, total));
        assertEquals(0, new BigDecimal("75000").compareTo(GioHangService.payable(total, voucher)));
        assertFalse(GioHangService.eligible(voucher, total.subtract(BigDecimal.ONE)));
        voucher.setSoLuong("0");
        assertFalse(GioHangService.eligible(voucher, total));
        voucher.setSoLuong("bad");
        assertFalse(GioHangService.eligible(voucher, total));
        voucher.setSoLuong("1");
        voucher.setLoaikhachhang(false);
        assertFalse(GioHangService.eligible(voucher, total));
        voucher.setLoaikhachhang(true);
        voucher.setNgayketthuc(today.minusDays(1));
        assertFalse(GioHangService.eligible(voucher, total));
    }

    @Test
    void amountUsesLongArithmetic() {
        String url = gateway.createOrder(19, new BigDecimal("30000000"), "127.0.0.1");
        assertTrue(url.contains("vnp_Amount=3000000000"));
        assertTrue(url.contains("vnp_TxnRef=PANDA19"));
    }

    @Test
    void trimsConfigAndNormalizesForwardedIpv4() {
        VNPayService padded = new VNPayService(" merchant ", " test-key ", " https://example.invalid/pay ", " https://example.invalid/result ");
        String url = padded.createOrder(21, new BigDecimal("10000"), "203.0.113.5, 10.0.0.1");
        assertTrue(url.startsWith("https://example.invalid/pay?"));
        assertTrue(url.contains("vnp_TmnCode=merchant"));
        assertTrue(url.contains("vnp_IpAddr=203.0.113.5"));

        String loopbackUrl = padded.createOrder(22, new BigDecimal("10000"), "0:0:0:0:0:0:0:1");
        assertTrue(loopbackUrl.contains("vnp_IpAddr=127.0.0.1"));
    }

    @Test
    void overridesLocalhostReturnUrlOnPublicHost() {
        VNPayService localDefault = new VNPayService("merchant", "test-key", "https://example.invalid/pay",
                "http://localhost:8080/api/vnpay-payment");
        String url = localDefault.createOrder(23, new BigDecimal("10000"), "127.0.0.1",
                "https://panda-shirt.onrender.com/api/vnpay-payment");
        assertTrue(url.contains("vnp_ReturnUrl=https%3A%2F%2Fpanda-shirt.onrender.com%2Fapi%2Fvnpay-payment"));
    }
}
