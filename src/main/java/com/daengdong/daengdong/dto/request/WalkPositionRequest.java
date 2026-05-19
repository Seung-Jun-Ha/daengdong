package com.daengdong.daengdong.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.*;
import java.time.LocalDateTime;

@Getter @Setter
public class WalkPositionRequest {
    @NotNull
    private Double lat;

    @NotNull
    private Double lng;

    private LocalDateTime recordedAt;
    private Double distanceFromPreviousMeters;
    private Double groundTemperature;
    private String note;
}
