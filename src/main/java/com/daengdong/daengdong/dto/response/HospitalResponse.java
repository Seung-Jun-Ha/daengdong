package com.daengdong.daengdong.dto.response;

import lombok.*;

@Getter @Builder
public class HospitalResponse {
    private String name;
    private String phone;
    private String address;
    private String roadAddress;
    private Double latitude;
    private Double longitude;
    private Double distanceMeters;
    private Boolean openNow;
    private String source;
    private String externalId;
}
