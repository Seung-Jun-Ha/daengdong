package com.daengdong.daengdong.controller;

import com.daengdong.daengdong.dto.response.*;
import com.daengdong.daengdong.service.EnvironmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/environment")
@RequiredArgsConstructor
public class EnvironmentController {

    private final EnvironmentService environmentService;

    @GetMapping("/weather")
    public ResponseEntity<ApiResponse<EnvironmentResponse>> getWeather(
            @RequestParam Double lat,
            @RequestParam Double lng) {
        return ResponseEntity.ok(ApiResponse.ok("날씨 정보 조회 성공", environmentService.getWeather(lat, lng)));
    }

    @GetMapping("/ground-temperature")
    public ResponseEntity<ApiResponse<EnvironmentResponse>> getGroundTemperature(
            @RequestParam Double airTemperature,
            @RequestParam Double insolation,
            @RequestParam(required = false) String material) {
        return ResponseEntity.ok(ApiResponse.ok("지면 온도 계산 성공",
                environmentService.getGroundTemperature(airTemperature, insolation, material)));
    }

    @GetMapping("/fine-dust")
    public ResponseEntity<ApiResponse<EnvironmentResponse>> getFineDust(
            @RequestParam Double lat,
            @RequestParam Double lng) {
        return ResponseEntity.ok(ApiResponse.ok("미세먼지 정보 조회 성공", environmentService.getFineDust(lat, lng)));
    }
}
