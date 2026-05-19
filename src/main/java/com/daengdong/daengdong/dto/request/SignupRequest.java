package com.daengdong.daengdong.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

@Getter @Setter
public class SignupRequest {

    @NotBlank @Size(min = 6, max = 20)
    @Pattern(regexp = "^[a-zA-Z0-9]+$", message = "영문+숫자만 가능합니다")
    private String username;

    @NotBlank @Size(min = 8)
    private String password;

    @NotBlank @Size(min = 2, max = 12)
    private String nickname;

    @Email(message = "이메일 형식이 올바르지 않습니다")
    private String email;

    private String profileImageUrl;
}
