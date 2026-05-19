package com.daengdong.daengdong.dto.request;

import lombok.*;

@Getter @Setter
public class RiskCheckRequest {
    private Long dogId;
    private Double groundTemperature;
    private Integer humidity;
    private String fineDust;
}
