package com.daengdong.daengdong.dto.response;

import lombok.*;

@Getter @Builder
public class NotificationSettingResponse {
    private Boolean pushEnabled;
    private Boolean weatherAlertEnabled;
    private Boolean walkReminderEnabled;
    private Boolean marketingEnabled;
    private Integer riskTemperature;
    private Integer riskHumidity;
    private String riskFineDust;
}
