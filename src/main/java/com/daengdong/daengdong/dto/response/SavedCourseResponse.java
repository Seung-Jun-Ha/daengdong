package com.daengdong.daengdong.dto.response;

import lombok.*;
import java.time.LocalDateTime;
import java.util.List;

@Getter @Builder
public class SavedCourseResponse {
    private Long id;
    private Long dogId;
    private String dogName;
    private String name;
    private Double distanceMeters;
    private Integer shadeScore;
    private Integer safetyScore;
    private String crowdLevel;
    private Boolean bookmarked;
    private List<WalkRecordResponse.CoursePointResponse> course;
    private LocalDateTime createdAt;
    private String source;
}
