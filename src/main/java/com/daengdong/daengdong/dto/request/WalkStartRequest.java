package com.daengdong.daengdong.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.*;
import java.time.LocalDateTime;

@Getter @Setter
public class WalkStartRequest {
    @NotNull
    private Long dogId;

    private LocalDateTime startedAt;
    private String courseName;
    private Double startLat;
    private Double startLng;
}
