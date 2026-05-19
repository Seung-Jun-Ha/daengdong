package com.daengdong.daengdong.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter @Setter
public class UserProfileUpdateRequest {
    @Size(min = 2, max = 12, message = "닉네임은 2자 이상 12자 이하여야 합니다")
    private String nickname;

    @Email(message = "이메일 형식이 올바르지 않습니다")
    private String email;

    private String profileImageUrl;
    private Long primaryDogId;
}
