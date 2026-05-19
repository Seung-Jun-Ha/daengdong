package com.daengdong.daengdong.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.*;
import java.time.LocalDateTime;
import java.util.List;

@Getter @Setter
public class WalkRecordRequest {
    @NotNull
    private Long dogId;

    @NotNull
    private LocalDateTime startedAt;

    @NotNull
    private LocalDateTime endedAt;

    @PositiveOrZero
    private Long durationSeconds;

    @PositiveOrZero
    private Double distanceMeters;

    private Integer score;
    private String courseName;
    private String memo;
    private Boolean bookmarked;

    @Valid
    private WeatherRequest weather;

    @Valid
    private List<CoursePointRequest> course;

    @Getter @Setter
    public static class WeatherRequest {
        private Double temperature;
        private Integer humidity;
        private String fineDust;
        private Double groundTemperature;
        private Double windSpeed;
        private String description;
    }

    @Getter @Setter
    public static class CoursePointRequest {
        @NotNull
        private Double lat;

        @NotNull
        private Double lng;

        private LocalDateTime recordedAt;
        private Double groundTemperature;
        private String note;
    }
}
