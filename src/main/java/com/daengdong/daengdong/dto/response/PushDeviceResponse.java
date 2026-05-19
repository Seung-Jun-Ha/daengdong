package com.daengdong.daengdong.dto.response;

import lombok.*;
import java.time.LocalDateTime;

@Getter @Builder
public class PushDeviceResponse {
    private Long id;
    private String deviceToken;
    private String platform;
    private LocalDateTime createdAt;
}
