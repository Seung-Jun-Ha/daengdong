package com.daengdong.daengdong.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter @Setter
public class NicknameUpdateRequest {
    @NotBlank
    @Size(min = 2, max = 12, message = "닉네임은 2자 이상 12자 이하여야 합니다")
    private String nickname;
}
