package com.daengdong.daengdong.dto.response;

import lombok.*;
import java.time.LocalDateTime;

@Getter @Builder
public class PasswordResetResponse {
    private String resetToken;
    private LocalDateTime expiresAt;
}
