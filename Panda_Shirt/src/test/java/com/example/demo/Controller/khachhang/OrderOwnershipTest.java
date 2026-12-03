package com.example.demo.Controller.khachhang;

import com.example.demo.entity.DonHang;
import com.example.demo.entity.HoaDon;
import com.example.demo.respository.nhanVien.DonHangRepository;
import com.example.demo.service.HDCTService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderOwnershipTest {
    @Mock DonHangRepository orders;
    @Mock HDCTService lines;
    @InjectMocks TrangChuController controller;

    @Test
    void orderDetailsOnlyLoadForAuthenticatedOwner() {
        var order = new DonHang();
        order.setHoaDon(new HoaDon(4));
        when(orders.findByIdAndKhachHang_TaiKhoan_TenDangNhap(8, "other")).thenReturn(Optional.empty());
        when(orders.findByIdAndKhachHang_TaiKhoan_TenDangNhap(8, "owner")).thenReturn(Optional.of(order));
        var model = new ExtendedModelMap();

        var missing = assertThrows(ResponseStatusException.class, () ->
                controller.chiTietHoaDon(8, new TestingAuthenticationToken("other", null), model));
        assertEquals(HttpStatus.NOT_FOUND, missing.getStatusCode());
        assertTrue(model.isEmpty());
        verifyNoInteractions(lines);

        assertEquals("khachhang/TaiKhoan :: chiTiet",
                controller.chiTietHoaDon(8, new TestingAuthenticationToken("owner", null), model));
        assertSame(order, model.get("DonHang"));
    }
}
