package com.daengdong.daengdong.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "notification_settings")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class NotificationSetting {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Builder.Default
    private Boolean pushEnabled = true;

    @Builder.Default
    private Boolean weatherAlertEnabled = true;

    @Builder.Default
    private Boolean walkReminderEnabled = false;

    @Builder.Default
    private Boolean marketingEnabled = false;

    @Builder.Default
    private Integer riskTemperature = 45;

    @Builder.Default
    private Integer riskHumidity = 80;

    @Builder.Default
    private String riskFineDust = "BAD";
}
