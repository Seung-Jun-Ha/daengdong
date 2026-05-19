package com.daengdong.daengdong.dto.request;

import lombok.*;

@Getter @Setter
public class NotificationSettingRequest {
    private Boolean pushEnabled;
    private Boolean weatherAlertEnabled;
    private Boolean walkReminderEnabled;
    private Boolean marketingEnabled;
    private Integer riskTemperature;
    private Integer riskHumidity;
    private String riskFineDust;
}
