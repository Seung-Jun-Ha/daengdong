package com.daengdong.daengdong.dto.response;

import lombok.*;

@Getter @Builder
public class WalkStatsResponse {
    private Long walkCount;
    private Double totalDistanceMeters;
    private Long totalDurationSeconds;
    private Double averageScore;
    private Double longestDistanceMeters;
}
