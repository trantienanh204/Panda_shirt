package com.example.demo.service;

import com.example.demo.entity.KhachHang;
import com.example.demo.entity.NhanVien;
import com.example.demo.entity.TaiKhoan;
import com.example.demo.respository.TaiKhoanRepo;
import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class QuenmatkhauServiceTest {
    @Test
    void savesTheSameBcryptHashForLoginAndLinkedProfiles() {
        QuenmatkhauService service = new QuenmatkhauService(null);
        service.taiKhoanRepo = mock(TaiKhoanRepo.class);
        TaiKhoan account = new TaiKhoan();
        account.setNhanVien(new NhanVien());
        account.setKhachHang(new KhachHang());

        service.updatePassword(account, "new password");

        assertTrue(BCrypt.checkpw("new password", account.getMatKhau()));
        assertEquals(account.getMatKhau(), account.getNhanVien().getMatkhau());
        assertEquals(account.getMatKhau(), account.getKhachHang().getMatkhau());
        verify(service.taiKhoanRepo).save(account);
    }

    @Test
    void rejectsBlankAndOverlongPasswordsBeforeBcryptTruncation() {
        assertFalse(QuenmatkhauService.validNewPassword("   "));
        assertTrue(QuenmatkhauService.validNewPassword("é".repeat(36)));
        assertFalse(QuenmatkhauService.validNewPassword("é".repeat(37)));
    }
}
