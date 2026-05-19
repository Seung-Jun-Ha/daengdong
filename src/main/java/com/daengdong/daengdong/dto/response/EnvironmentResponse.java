package com.daengdong.daengdong.dto.response;

import lombok.*;

@Getter @Builder
public class EnvironmentResponse {
    private Double latitude;
    private Double longitude;
    private Double temperature;
    private Integer humidity;
    private Double windSpeed;
    private String fineDust;
    private Integer fineDustValue;
    private Double insolation;
    private Double groundTemperature;
    private String material;
    private String riskLevel;
    private Integer riskScore;
    private String source;
}
