package com.daengdong.daengdong.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter @Setter
public class FindUsernameRequest {
    @NotBlank
    @Email(message = "이메일 형식이 올바르지 않습니다")
    private String email;

    private String nickname;
}
