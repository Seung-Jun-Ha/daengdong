package com.daengdong.daengdong.dto.response;

import lombok.*;
import java.time.LocalDateTime;

@Getter @Builder
public class BadgeResponse {
    private Long id;
    private String code;
    private String name;
    private String description;
    private LocalDateTime earnedAt;
}
