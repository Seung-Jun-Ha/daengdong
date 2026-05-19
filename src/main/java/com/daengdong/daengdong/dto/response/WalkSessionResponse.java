package com.daengdong.daengdong.dto.response;

import lombok.*;
import java.time.LocalDateTime;
import java.util.List;

@Getter @Builder
public class WalkSessionResponse {
    private Long id;
    private Long dogId;
    private String dogName;
    private LocalDateTime startedAt;
    private String courseName;
    private Double startLat;
    private Double startLng;
    private String status;
    private List<WalkRecordResponse.CoursePointResponse> positions;
}
