package com.daengdong.daengdong.dto.request;

import jakarta.validation.Valid;
import lombok.*;
import java.time.LocalDateTime;

@Getter @Setter
public class WalkEndRequest {
    private LocalDateTime endedAt;
    private Double distanceMeters;
    private Integer score;
    private String memo;
    private Boolean bookmarked;

    @Valid
    private WalkRecordRequest.WeatherRequest weather;
}
