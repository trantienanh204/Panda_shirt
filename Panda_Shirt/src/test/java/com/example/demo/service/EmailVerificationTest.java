package com.example.demo.service;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import java.time.Instant;

import static com.example.demo.service.EmailVerification.PASSWORD_RESET;
import static com.example.demo.service.EmailVerification.REGISTRATION;
import static org.junit.jupiter.api.Assertions.*;

class EmailVerificationTest {
    private final MockHttpSession session = new MockHttpSession();
    private final String email = "user@example.com";

    @Test
    void verificationIsBoundToItsPurposeEmailAndSessionAndCanBeConsumedOnce() {
        REGISTRATION.issued(session, email, "123456");
        assertFalse(REGISTRATION.verify(new MockHttpSession(), "123456"));
        assertFalse(PASSWORD_RESET.verify(session, "123456"));
        assertTrue(REGISTRATION.verify(session, "123456"));
        assertFalse(REGISTRATION.verify(session, "123456"));
        assertFalse(REGISTRATION.consume(session, "other@example.com"));
        assertTrue(REGISTRATION.consume(session, email));
        assertFalse(REGISTRATION.consume(session, email));
    }

    @Test
    void replacesOldCodesAndLimitsAttempts() {
        PASSWORD_RESET.issued(session, email, "123456");
        PASSWORD_RESET.issued(session, email, "654321");
        for (int attempt = 0; attempt < 5; attempt++) {
            assertFalse(PASSWORD_RESET.verify(session, "123456"));
        }
        assertFalse(PASSWORD_RESET.verify(session, "654321"));
    }

    @Test
    void enforcesExpiryAtVerificationAndAtSubmission() {
        session.setAttribute(PASSWORD_RESET.name(), new EmailVerification.Challenge(email, "123456", Instant.EPOCH, 5));
        assertFalse(PASSWORD_RESET.verify(session, "123456"));
        session.setAttribute(PASSWORD_RESET.name(), new EmailVerification.Challenge(email, null, Instant.EPOCH, 0));
        assertFalse(PASSWORD_RESET.consume(session, email));
    }
}
