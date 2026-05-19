package com.daengdong.daengdong.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class EmailService {

    @Value("${app.email.dev-mode:true}")
    private boolean devMode;

    public boolean isDevMode() {
        return devMode;
    }

    public void sendPasswordReset(String email, String token) {
        log.info("[DEV EMAIL] password reset email={} token={}", email, token);
    }

    public void sendEmailVerification(String email, String token) {
        log.info("[DEV EMAIL] email verification email={} token={}", email, token);
    }
}
