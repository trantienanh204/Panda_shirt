package com.example.demo.service;

import jakarta.servlet.http.HttpSession;
import org.springframework.web.util.WebUtils;

import java.io.Serializable;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.regex.Pattern;

public enum EmailVerification {
    REGISTRATION(Duration.ofMinutes(1)), PASSWORD_RESET(Duration.ofSeconds(30));

    private static final Duration FORM_LIFETIME = Duration.ofMinutes(10);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Pattern EMAIL = Pattern.compile("[A-Za-z0-9._%+-]+@(?:[A-Za-z0-9-]+\\.)+[A-Za-z]{2,63}");
    private final Duration lifetime;

    EmailVerification(Duration lifetime) {
        this.lifetime = lifetime;
    }

    public static boolean validAddress(String email) {
        return email != null && EMAIL.matcher(email).matches();
    }

    public static String newCode() {
        return Integer.toString(100000 + RANDOM.nextInt(900000));
    }

    record Challenge(String email, String code, Instant expires, int attempts) implements Serializable {}

    private Challenge state(HttpSession session) {
        return (Challenge) session.getAttribute(name());
    }

    public void clear(HttpSession session) {
        synchronized (WebUtils.getSessionMutex(session)) {
            session.removeAttribute(name());
        }
    }

    public void issued(HttpSession session, String email, String code) {
        synchronized (WebUtils.getSessionMutex(session)) {
            session.setAttribute(name(), new Challenge(email, code, Instant.now().plus(lifetime), 5));
        }
    }

    public String pendingEmail(HttpSession session) {
        Challenge challenge = state(session);
        return challenge != null && challenge.code() != null ? challenge.email() : null;
    }

    public boolean verify(HttpSession session, String submitted) {
        synchronized (WebUtils.getSessionMutex(session)) {
            Challenge challenge = state(session);
            if (challenge == null || challenge.code() == null) {
                return false;
            }
            if (!Instant.now().isBefore(challenge.expires())) {
                session.removeAttribute(name());
                return false;
            }
            if (!challenge.code().equals(submitted)) {
                if (challenge.attempts() == 1) {
                    session.removeAttribute(name());
                } else {
                    session.setAttribute(name(), new Challenge(challenge.email(), challenge.code(),
                            challenge.expires(), challenge.attempts() - 1));
                }
                return false;
            }
            session.setAttribute(name(), new Challenge(challenge.email(), null, Instant.now().plus(FORM_LIFETIME), 0));
            return true;
        }
    }

    public String verifiedEmail(HttpSession session) {
        Challenge challenge = state(session);
        return challenge != null && challenge.code() == null && Instant.now().isBefore(challenge.expires())
                ? challenge.email() : null;
    }

    public boolean consume(HttpSession session, String email) {
        synchronized (WebUtils.getSessionMutex(session)) {
            if (email == null || !email.equals(verifiedEmail(session))) {
                return false;
            }
            session.removeAttribute(name());
            return true;
        }
    }
}
