package com.daengdong.daengdong.dto.response;

import lombok.*;
import java.time.LocalDateTime;
import java.util.List;

@Getter @Builder
public class WalkRecordResponse {
    private Long id;
    private Long dogId;
    private String dogName;
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;
    private Long durationSeconds;
    private Double distanceMeters;
    private Integer score;
    private String courseName;
    private String memo;
    private Boolean bookmarked;
    private WeatherResponse weather;
    private List<CoursePointResponse> course;
    private LocalDateTime createdAt;

    @Getter @Builder
    public static class WeatherResponse {
        private Double temperature;
        private Integer humidity;
        private String fineDust;
        private Double groundTemperature;
        private Double windSpeed;
        private String description;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CoursePointResponse {
        private Double lat;
        private Double lng;
        private LocalDateTime recordedAt;
        private Double groundTemperature;
        private String note;
        private double distance;
    }
}
