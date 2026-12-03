package com.example.demo.Controller;

import com.example.demo.Controller.quenmatkhau.quenmatkhauController;
import com.example.demo.entity.TaiKhoan;
import com.example.demo.service.QuenmatkhauService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import static com.example.demo.service.EmailVerification.REGISTRATION;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccountVerificationTest {
    private final MockHttpSession session = new MockHttpSession();
    private final ExtendedModelMap model = new ExtendedModelMap();
    private final RedirectAttributesModelMap redirect = new RedirectAttributesModelMap();
    private final String email = "customer@example.com";

    @Test
    void resetRequiresItsOwnCodeAndOnlyChangesPasswordOnce() {
        QuenmatkhauService service = mock(QuenmatkhauService.class);
        TaiKhoan account = new TaiKhoan();
        account.setTenDangNhap(email);
        when(service.timkiemnhanvien(email)).thenReturn(account);
        when(service.sendEmail(eq(email), anyString())).thenReturn(true);
        quenmatkhauController controller = new quenmatkhauController(service);
        REGISTRATION.issued(session, email, "123456");
        assertTrue(REGISTRATION.verify(session, "123456"));

        assertEquals("quenmatkhau/nhapcapcha", controller.guimail(email, session, model));
        assertEquals("quenmatkhau/QuenMatKhai", controller.doiMatKhau("password", "password", session, model, redirect));
        verify(service, never()).updatePassword(any(), anyString());
        ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
        verify(service).sendEmail(eq(email), code.capture());
        assertEquals("quenmatkhau/DoiMatKhau", controller.xacNhanOTP(code.getValue(), session, model));
        assertEquals("quenmatkhau/DoiMatKhau", controller.doiMatKhau("password", "different", session, model, redirect));
        assertEquals("redirect:/panda/login", controller.doiMatKhau("password", "password", session, model, redirect));
        assertEquals("quenmatkhau/QuenMatKhai", controller.doiMatKhau("password", "password", session, model, redirect));
        verify(service).updatePassword(account, "password");
    }

    @Test
    void registrationRequiresTheEmailVerifiedForRegistration() {
        RegisterController controller = new RegisterController();
        assertEquals("redirect:/panda/verify", controller.register(session, model));
        REGISTRATION.issued(session, email, "123456");
        assertEquals("redirect:/panda/verify", controller.register(session, model, redirect, email, "Khách", "0901234567"));
        assertTrue(REGISTRATION.verify(session, "123456"));
        assertEquals("Register", controller.register(session, model));
        assertEquals(email, model.get("email"));
        assertEquals("redirect:/panda/verify", controller.register(session, model, redirect,
                "someone@example.com", "Khách", "0901234567"));
    }
}
