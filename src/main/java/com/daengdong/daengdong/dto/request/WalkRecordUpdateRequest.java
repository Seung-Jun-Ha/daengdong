package com.daengdong.daengdong.dto.request;

import jakarta.validation.Valid;
import lombok.*;
import java.time.LocalDateTime;
import java.util.List;

@Getter @Setter
public class WalkRecordUpdateRequest {
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;
    private Long durationSeconds;
    private Double distanceMeters;
    private Integer score;
    private String courseName;
    private String memo;
    private Boolean bookmarked;

    @Valid
    private WalkRecordRequest.WeatherRequest weather;

    @Valid
    private List<WalkRecordRequest.CoursePointRequest> course;
}
