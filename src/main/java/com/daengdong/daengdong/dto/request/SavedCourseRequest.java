package com.daengdong.daengdong.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import java.util.List;

@Getter @Setter
public class SavedCourseRequest {
    private Long dogId;

    @NotBlank
    private String name;

    private Double distanceMeters;
    private Integer shadeScore;
    private Integer safetyScore;
    private String crowdLevel;
    private Boolean bookmarked;

    @Valid
    private List<WalkRecordRequest.CoursePointRequest> course;
}
