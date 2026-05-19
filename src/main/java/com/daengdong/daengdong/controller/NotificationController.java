package com.daengdong.daengdong.controller;

import com.daengdong.daengdong.dto.request.*;
import com.daengdong.daengdong.dto.response.*;
import com.daengdong.daengdong.security.JwtUtil;
import com.daengdong.daengdong.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final JwtUtil jwtUtil;

    private Long userId(String auth) {
        return jwtUtil.getUserIdFromHeader(auth);
    }

    @GetMapping("/settings")
    public ResponseEntity<ApiResponse<NotificationSettingResponse>> getSettings(
            @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(ApiResponse.ok("알림 설정 조회 성공", notificationService.getSettings(userId(auth))));
    }

    @PutMapping("/settings")
    public ResponseEntity<ApiResponse<NotificationSettingResponse>> updateSettings(
            @RequestHeader("Authorization") String auth,
            @RequestBody NotificationSettingRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("알림 설정 수정 성공", notificationService.updateSettings(userId(auth), request)));
    }

    @PostMapping("/risk-check")
    public ResponseEntity<ApiResponse<RiskCheckResponse>> checkRisk(
            @RequestHeader("Authorization") String auth,
            @RequestBody RiskCheckRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("위험도 확인 성공", notificationService.checkRisk(userId(auth), request)));
    }
}
