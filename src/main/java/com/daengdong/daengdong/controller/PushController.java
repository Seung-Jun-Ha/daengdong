package com.daengdong.daengdong.controller;

import com.daengdong.daengdong.dto.request.PushDeviceRequest;
import com.daengdong.daengdong.dto.response.*;
import com.daengdong.daengdong.security.JwtUtil;
import com.daengdong.daengdong.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/push")
@RequiredArgsConstructor
public class PushController {

    private final NotificationService notificationService;
    private final JwtUtil jwtUtil;

    private Long userId(String auth) {
        return jwtUtil.getUserIdFromHeader(auth);
    }

    @PostMapping("/devices")
    public ResponseEntity<ApiResponse<PushDeviceResponse>> register(
            @RequestHeader("Authorization") String auth,
            @Valid @RequestBody PushDeviceRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("푸시 기기 등록 성공", notificationService.registerDevice(userId(auth), request)));
    }

    @GetMapping("/devices")
    public ResponseEntity<ApiResponse<List<PushDeviceResponse>>> getDevices(
            @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(ApiResponse.ok("푸시 기기 조회 성공", notificationService.getDevices(userId(auth))));
    }

    @DeleteMapping("/devices/{deviceId}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @RequestHeader("Authorization") String auth,
            @PathVariable Long deviceId) {
        notificationService.deleteDevice(userId(auth), deviceId);
        return ResponseEntity.ok(ApiResponse.ok("푸시 기기 삭제 성공", null));
    }
}
