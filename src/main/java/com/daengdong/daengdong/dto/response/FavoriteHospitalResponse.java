package com.daengdong.daengdong.dto.response;

import lombok.*;
import java.time.LocalDateTime;

@Getter @Builder
public class FavoriteHospitalResponse {
    private Long id;
    private String name;
    private String phone;
    private String address;
    private String roadAddress;
    private Double latitude;
    private Double longitude;
    private String externalId;
    private String source;
    private LocalDateTime createdAt;
}
