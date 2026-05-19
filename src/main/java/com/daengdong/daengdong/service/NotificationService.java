package com.daengdong.daengdong.service;

import com.daengdong.daengdong.dto.request.*;
import com.daengdong.daengdong.dto.response.*;
import com.daengdong.daengdong.entity.*;
import com.daengdong.daengdong.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional
public class NotificationService {

    private final NotificationSettingRepository notificationSettingRepository;
    private final PushDeviceTokenRepository pushDeviceTokenRepository;
    private final UserRepository userRepository;
    private final DogRepository dogRepository;

    public NotificationSettingResponse getSettings(Long userId) {
        return toResponse(getOrCreate(userId));
    }

    public NotificationSettingResponse updateSettings(Long userId, NotificationSettingRequest request) {
        NotificationSetting setting = getOrCreate(userId);
        if (request.getPushEnabled() != null) setting.setPushEnabled(request.getPushEnabled());
        if (request.getWeatherAlertEnabled() != null) setting.setWeatherAlertEnabled(request.getWeatherAlertEnabled());
        if (request.getWalkReminderEnabled() != null) setting.setWalkReminderEnabled(request.getWalkReminderEnabled());
        if (request.getMarketingEnabled() != null) setting.setMarketingEnabled(request.getMarketingEnabled());
        if (request.getRiskTemperature() != null) setting.setRiskTemperature(request.getRiskTemperature());
        if (request.getRiskHumidity() != null) setting.setRiskHumidity(request.getRiskHumidity());
        if (request.getRiskFineDust() != null) setting.setRiskFineDust(request.getRiskFineDust());
        return toResponse(setting);
    }

    public RiskCheckResponse checkRisk(Long userId, RiskCheckRequest request) {
        NotificationSetting setting = getOrCreate(userId);
        Dog dog = request.getDogId() != null
                ? dogRepository.findByIdAndUserId(request.getDogId(), userId)
                        .orElseThrow(() -> new IllegalArgumentException("강아지를 찾을 수 없습니다."))
                : null;

        List<String> reasons = new ArrayList<>();
        int score = 0;
        int tempLimit = dog != null && dog.getWarningTemperature() != null ? dog.getWarningTemperature() : setting.getRiskTemperature();
        int humidityLimit = dog != null && dog.getWarningHumidity() != null ? dog.getWarningHumidity() : setting.getRiskHumidity();

        if (request.getGroundTemperature() != null && request.getGroundTemperature() >= tempLimit) {
            reasons.add("지면 온도 기준 초과");
            score += 45;
        }
        if (request.getHumidity() != null && request.getHumidity() >= humidityLimit) {
            reasons.add("습도 기준 초과");
            score += 25;
        }
        if (request.getFineDust() != null && isDustRisk(request.getFineDust(), dog != null ? dog.getWarningFineDust() : setting.getRiskFineDust())) {
            reasons.add("미세먼지 기준 초과");
            score += 30;
        }
        if (dog != null && Boolean.TRUE.equals(dog.getHeatSensitive())) {
            reasons.add("더위 민감 강아지");
            score += 10;
        }
        if (dog != null && Boolean.TRUE.equals(dog.getRespiratorySensitive())) {
            reasons.add("호흡기 민감 강아지");
            score += 10;
        }

        score = Math.min(score, 100);
        return RiskCheckResponse.builder()
                .riskScore(score)
                .riskLevel(score >= 70 ? "DANGER" : score >= 40 ? "CAUTION" : "SAFE")
                .reasons(reasons)
                .build();
    }

    public PushDeviceResponse registerDevice(Long userId, PushDeviceRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("유저를 찾을 수 없습니다."));
        PushDeviceToken token = pushDeviceTokenRepository.findByUserIdAndDeviceToken(userId, request.getDeviceToken())
                .orElseGet(() -> pushDeviceTokenRepository.save(PushDeviceToken.builder()
                        .user(user)
                        .deviceToken(request.getDeviceToken())
                        .platform(request.getPlatform())
                        .build()));
        token.setPlatform(request.getPlatform());
        return toResponse(token);
    }

    @Transactional(readOnly = true)
    public List<PushDeviceResponse> getDevices(Long userId) {
        return pushDeviceTokenRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    public void deleteDevice(Long userId, Long deviceId) {
        PushDeviceToken token = pushDeviceTokenRepository.findByIdAndUserId(deviceId, userId)
                .orElseThrow(() -> new IllegalArgumentException("푸시 기기를 찾을 수 없습니다."));
        pushDeviceTokenRepository.delete(token);
    }

    private NotificationSetting getOrCreate(Long userId) {
        return notificationSettingRepository.findByUserId(userId)
                .orElseGet(() -> {
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new IllegalArgumentException("유저를 찾을 수 없습니다."));
                    return notificationSettingRepository.save(NotificationSetting.builder().user(user).build());
                });
    }

    private boolean isDustRisk(String value, String limit) {
        return dustRank(value) >= dustRank(limit);
    }

    private int dustRank(String value) {
        if (value == null) return 0;
        return switch (value.toUpperCase()) {
            case "NORMAL" -> 1;
            case "BAD" -> 2;
            case "VERY_BAD" -> 3;
            default -> 0;
        };
    }

    private NotificationSettingResponse toResponse(NotificationSetting setting) {
        return NotificationSettingResponse.builder()
                .pushEnabled(setting.getPushEnabled())
                .weatherAlertEnabled(setting.getWeatherAlertEnabled())
                .walkReminderEnabled(setting.getWalkReminderEnabled())
                .marketingEnabled(setting.getMarketingEnabled())
                .riskTemperature(setting.getRiskTemperature())
                .riskHumidity(setting.getRiskHumidity())
                .riskFineDust(setting.getRiskFineDust())
                .build();
    }

    private PushDeviceResponse toResponse(PushDeviceToken token) {
        return PushDeviceResponse.builder()
                .id(token.getId())
                .deviceToken(token.getDeviceToken())
                .platform(token.getPlatform())
                .createdAt(token.getCreatedAt())
                .build();
    }
}
