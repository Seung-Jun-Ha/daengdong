package com.daengdong.daengdong.dto.response;

import lombok.*;
import java.util.List;

@Getter @Builder
public class RiskCheckResponse {
    private String riskLevel;
    private Integer riskScore;
    private List<String> reasons;
}
