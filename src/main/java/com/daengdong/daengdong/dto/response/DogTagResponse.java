package com.daengdong.daengdong.dto.response;

import lombok.*;
import java.time.LocalDateTime;

@Getter @Builder
public class DogTagResponse {
    private Long id;
    private String name;
    private String color;
    private LocalDateTime createdAt;
}
