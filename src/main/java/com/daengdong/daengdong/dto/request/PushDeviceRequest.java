package com.daengdong.daengdong.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter @Setter
public class PushDeviceRequest {
    @NotBlank
    private String deviceToken;

    private String platform;
}
