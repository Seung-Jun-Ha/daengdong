package com.daengdong.daengdong.dto.response;

import lombok.*;
import java.time.LocalDateTime;

@Getter @Builder
public class EmailTokenResponse {
    private String token;
    private LocalDateTime expiresAt;
    private Boolean devMode;
}
