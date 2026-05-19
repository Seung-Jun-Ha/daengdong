package com.daengdong.daengdong.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter @Setter
public class EmailVerificationRequest {
    @NotBlank
    private String token;
}
