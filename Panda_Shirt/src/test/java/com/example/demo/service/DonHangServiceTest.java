package com.example.demo.service;

import com.example.demo.entity.DonHang;
import com.example.demo.entity.HoaDon;
import com.example.demo.entity.HoaDonCT;
import com.example.demo.entity.KhachHang;
import com.example.demo.entity.NhanVien;
import com.example.demo.entity.SanPhamChiTiet;
import com.example.demo.entity.Voucher;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:panda;MODE=MSSQLServer",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class DonHangServiceTest {
    @Autowired DonHangService service;
    @Autowired EntityManager em;
    @Autowired TransactionTemplate tx;

    private final NhanVien staff = new NhanVien();
    private final DonHang order = new DonHang();
    private final Voucher voucher = new Voucher();
    private final SanPhamChiTiet first = new SanPhamChiTiet();
    private final SanPhamChiTiet second = new SanPhamChiTiet();

    @BeforeEach
    void createOrder() {
        tx.executeWithoutResult(ignored -> {
            staff.setManhanvien("NV");
            staff.setTennhanvien("Nhân viên");
            staff.setChucvu("Nhân viên");
            staff.setTaiKhoan(account());
            em.persist(staff);
            KhachHang customer = new KhachHang();
            customer.setTenkhachhang("Khách hàng");
            customer.setSdt("0123456789");
            customer.setTaiKhoan(account());
            em.persist(customer);
            voucher.setSoLuong("4");
            em.persist(voucher);
            HoaDon invoice = new HoaDon();
            invoice.setKhachHang(customer);
            invoice.setVoucher(voucher);
            em.persist(invoice);
            for (SanPhamChiTiet product : new SanPhamChiTiet[]{first, second}) {
                product.setSoluongsanpham(3);
                em.persist(product);
                HoaDonCT line = new HoaDonCT();
                line.setHoaDon(invoice);
                line.setSanPhamChiTiet(product);
                line.setSoluong(2);
                em.persist(line);
            }
            order.setHoaDon(invoice);
            order.setTrangThai("Chờ duyệt");
            em.persist(order);
        });
    }

    @Test
    void insufficientSecondProductRollsBackWholeApproval() {
        tx.executeWithoutResult(ignored -> em.find(SanPhamChiTiet.class, second.getId()).setSoluongsanpham(1));
        assertThrows(IllegalStateException.class, () -> service.approve(order.getId(), staff));
        assertEquals(3, stock(first));
        assertEquals(1, stock(second));
        assertEquals("Chờ duyệt", em.find(DonHang.class, order.getId()).getTrangThai());
    }

    @Test
    void rejectingUnapprovedOrderOnlyRestoresVoucherOnce() {
        service.reject(order.getId(), staff, "Khách hủy");
        assertThrows(IllegalStateException.class, () -> service.reject(order.getId(), staff, "Khách hủy"));
        assertEquals(3, stock(first));
        assertEquals("5", em.find(Voucher.class, voucher.getId()).getSoLuong());
    }

    @Test
    void rejectsReplayedApprovalAndRestoresDispatchedStockOnce() {
        service.approve(order.getId(), staff);
        assertThrows(IllegalStateException.class, () -> service.approve(order.getId(), staff));
        assertEquals(1, stock(first));
        service.ship(order.getId());
        service.reject(order.getId(), staff, "Giao không thành công");
        assertThrows(IllegalStateException.class, () -> service.complete(order.getId()));
        assertThrows(IllegalStateException.class, () -> service.reject(order.getId(), staff, "Lặp"));
        assertEquals(3, stock(first));
        assertEquals(3, stock(second));
        assertEquals("5", em.find(Voucher.class, voucher.getId()).getSoLuong());
    }

    @Test
    void cannotSkipPaymentOrShippingOrCancelCompletedOrder() {
        tx.executeWithoutResult(ignored -> em.find(DonHang.class, order.getId()).setTrangThai("Chờ thanh toán"));
        assertThrows(IllegalStateException.class, () -> service.approve(order.getId(), staff));
        assertThrows(IllegalStateException.class, () -> service.reject(order.getId(), staff, "Hủy"));
        tx.executeWithoutResult(ignored -> em.find(DonHang.class, order.getId()).setTrangThai("Chờ duyệt"));
        assertThrows(IllegalStateException.class, () -> service.ship(order.getId()));
        service.approve(order.getId(), staff);
        assertThrows(IllegalStateException.class, () -> service.complete(order.getId()));
        service.ship(order.getId());
        service.complete(order.getId());
        assertEquals(0, em.find(DonHang.class, order.getId()).getHoaDon().getTttt());
        assertThrows(IllegalStateException.class, () -> service.reject(order.getId(), staff, "Hủy"));
        assertEquals(1, stock(first));
        assertEquals("4", em.find(Voucher.class, voucher.getId()).getSoLuong());
    }

    private com.example.demo.entity.TaiKhoan account() {
        var account = new com.example.demo.entity.TaiKhoan();
        account.setTenDangNhap(java.util.UUID.randomUUID().toString());
        account.setMatKhau("fixture");
        em.persist(account);
        return account;
    }

    private int stock(SanPhamChiTiet product) {
        return em.find(SanPhamChiTiet.class, product.getId()).getSoluongsanpham();
    }
}
