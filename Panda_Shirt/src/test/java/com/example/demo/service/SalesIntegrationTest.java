package com.example.demo.service;

import com.example.demo.Controller.admin.BanHang.BanHangOffline;
import com.example.demo.DTO.HoaDonCTDTO;
import com.example.demo.entity.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:sales;MODE=MSSQLServer",
        "spring.datasource.username=sa", "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop",
        "vnpay.tmn-code=test", "vnpay.hash-secret=test-only"
})
@org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
class SalesIntegrationTest {
    @Autowired org.springframework.test.web.servlet.MockMvc mvc;
    @Autowired EntityManager em;
    @Autowired TransactionTemplate tx;
    @Autowired CheckoutService checkout;
    @Autowired BanHangOffline counter;

    @Test
    void selectionDiscountAndPaymentAreAppliedToOnePersistedOrder() throws Exception {
        var customer = new KhachHang();
        var voucher = new Voucher();
        var selected = new GioHang();
        var retained = new GioHang();
        tx.executeWithoutResult(status -> {
            var account = new TaiKhoan();
            account.setTenDangNhap("buyer@example.test");
            account.setMatKhau("fixture");
            em.persist(account);
            customer.setTaiKhoan(account);
            customer.setTenkhachhang("Buyer");
            customer.setSdt("0912345678");
            customer.setDiachi("Test address");
            em.persist(customer);
            voucher.setMa("SALE"); voucher.setTrangThai(1); voucher.setLoaikhachhang(true);
            voucher.setNgaybatdau(LocalDate.now()); voucher.setNgayketthuc(LocalDate.now());
            voucher.setMucGiam("10"); voucher.setLoai(true); voucher.setSoLuong("1"); voucher.setDieuKien("0");
            em.persist(voucher);
            for (var row : List.of(selected, retained)) {
                row.setKhachHang(customer);
                row.setSanPhamChiTiet(product());
                row.setSoluong(2);
                em.persist(row);
            }
        });
        var session = new org.springframework.mock.web.MockHttpSession();
        var auth = org.springframework.security.authentication.UsernamePasswordAuthenticationToken.authenticated(
                "buyer@example.test", null, org.springframework.security.core.authority.AuthorityUtils.createAuthorityList("ROLE_KHACHHANG"));
        session.setAttribute("SPRING_SECURITY_CONTEXT", new org.springframework.security.core.context.SecurityContextImpl(auth));
        String preview = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/panda/giohang/thanhtoan").session(session))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(preview.contains("name=\"selectedItems\""));
        assertTrue(preview.contains("name=\"_csrf\""));
        var ids = List.of(selected.getId());
        String url = checkout.place("buyer@example.test", ids, "BankTransfer", "SALE", "", "127.0.0.1");
        int id = em.createQuery("select d.id from DonHang d where d.khachHang.id = :id", Integer.class)
                .setParameter("id", customer.getId()).getSingleResult();
        assertTrue(url.contains("vnp_TxnRef=PANDA" + id));
        assertTrue(url.contains("vnp_Amount=18000"));
        assertNotNull(em.find(GioHang.class, retained.getId()));
        assertNull(em.find(GioHang.class, selected.getId()));
        assertThrows(IllegalArgumentException.class, () -> checkout.place("buyer@example.test", ids, "COD", "", "", ""));
        assertEquals("04", checkout.confirm(id, "18100", "00", "00"));
        assertEquals("Chờ thanh toán", em.find(DonHang.class, id).getTrangThai());
        assertEquals("00", checkout.confirm(id, "18000", "00", "00"));
        assertEquals("02", checkout.confirm(id, "18000", "00", "00"));
        assertEquals("Chờ duyệt", em.find(DonHang.class, id).getTrangThai());
        assertEquals("0", em.find(Voucher.class, voucher.getId()).getSoLuong());
    }

    @Test
    void counterUpdatesOnlyTheSelectedDraftAtItsStoredPrice() {
        int productId = tx.execute(ignored -> product().getId());
        int first = newDraft(), second = newDraft();
        var request = new HoaDonCTDTO();
        request.setIdSanPhamCT(productId);
        request.setSoLuong(2);
        request.setDonGia(BigDecimal.ONE);
        counter.addLine(first, request);
        int lineId = em.createQuery("select l.id from HoaDonCT l where l.hoaDon.id = :id", Integer.class)
                .setParameter("id", first).getSingleResult();
        request.setIdHoadon(lineId);
        assertThrows(IllegalArgumentException.class, () -> counter.updateProduct(second, request));
        assertThrows(IllegalArgumentException.class, () -> counter.deleteHoaDonCT(second, lineId));
        assertEquals(0, new BigDecimal("200").compareTo(em.find(HoaDonCT.class, lineId).getTongtien()));
        tx.executeWithoutResult(status -> {
            var account = new TaiKhoan();
            account.setTenDangNhap("cashier");
            account.setMatKhau("fixture");
            em.persist(account);
            var staff = new NhanVien();
            staff.setTennhanvien("Cashier"); staff.setManhanvien("NV01"); staff.setChucvu("Staff");
            staff.setTrangthai(1);
            staff.setTinhtrang(true);
            staff.setTaiKhoan(account);
            em.persist(staff);
        });
        var cashier = org.springframework.security.core.userdetails.User.withUsername("cashier")
                .password("fixture").roles("NHANVIEN").build();
        var flash = new org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap();
        counter.thanhtoan(first, null, "", "0", "", "", "", "1", flash, cashier);
        assertThrows(IllegalArgumentException.class, () -> counter.thanhtoan(first, null, "", "0", "", "", "", "1", flash, cashier));
        assertEquals(3, em.find(SanPhamChiTiet.class, productId).getSoluongsanpham());
        assertEquals(0, new BigDecimal("200").compareTo(em.find(HoaDon.class, first).getThanhtien()));
    }

    @Test
    void vnpayReturnConfirmsOrderAndRendersResultPage() throws Exception {
        var row = new GioHang();
        var customer = new KhachHang();
        tx.executeWithoutResult(status -> {
            var account = new TaiKhoan();
            account.setTenDangNhap("vnpay-buyer@example.test");
            account.setMatKhau("fixture");
            em.persist(account);
            customer.setTaiKhoan(account);
            customer.setTenkhachhang("Vnpay Buyer");
            customer.setSdt("0912345679");
            customer.setDiachi("Test address");
            em.persist(customer);
            row.setKhachHang(customer);
            row.setSanPhamChiTiet(product());
            row.setSoluong(2);
            em.persist(row);
        });
        checkout.place("vnpay-buyer@example.test", List.of(row.getId()), "BankTransfer", "", "", "127.0.0.1");
        int orderId = em.createQuery("select d.id from DonHang d where d.khachHang.id = :id", Integer.class)
                .setParameter("id", customer.getId()).getSingleResult();

        String query = "vnp_Amount=20000&vnp_BankCode=NCB&vnp_PayDate=20261203193500&vnp_ResponseCode=00"
                + "&vnp_TmnCode=test&vnp_TransactionNo=14000001&vnp_TransactionStatus=00&vnp_TxnRef=PANDA" + orderId;
        String hash = com.example.demo.Controller.thanhtoanonline.VnpayConfig.hmacSHA512("test-only", query);

        String html = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/vnpay-payment?" + query + "&vnp_SecureHash=" + hash))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(html.contains("Thanh toán thành công"));
        assertTrue(html.contains("PANDA" + orderId));
        assertEquals("Chờ duyệt", em.find(DonHang.class, orderId).getTrangThai());
    }

    private int newDraft() {
        var response = (java.util.Map<?, ?>) counter.taohoadon().getBody();
        return (int) response.get("id");
    }

    private SanPhamChiTiet product() {
        var shirt = new SanPham();
        shirt.setMasp(java.util.UUID.randomUUID().toString().substring(0, 8));
        shirt.setTensp("Panda shirt");
        shirt.setTrangthai(1);
        em.persist(shirt);
        var variant = new SanPhamChiTiet();
        var size = new KichThuoc();
        size.setTen("M");
        em.persist(size);
        var color = new MauSac();
        color.setTen("Blue");
        em.persist(color);
        variant.setMauSac(color);
        variant.setKichThuoc(size);
        variant.setSanPham(shirt);
        variant.setTrangthai(true);
        variant.setDongia(100);
        variant.setSoluongsanpham(5);
        em.persist(variant);
        return variant;
    }
}
