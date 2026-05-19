package com.daengdong.daengdong.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter @Setter
public class DogTagRequest {
    @NotBlank
    @Size(max = 30, message = "태그 이름은 30자 이하여야 합니다")
    private String name;

    @Size(max = 20, message = "색상 값은 20자 이하여야 합니다")
    private String color;
}
