package com.daengdong.daengdong.controller;

import com.daengdong.daengdong.dto.response.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.time.LocalDateTime;
import java.util.Map;

@RestController
public class HealthController {

    @GetMapping("/")
    public ApiResponse<Map<String, Object>> root() {
        return health();
    }

    @GetMapping("/api/health")
    public ApiResponse<Map<String, Object>> health() {
        return ApiResponse.ok("댕동여지도 API 서버가 실행 중입니다.", Map.of(
                "status", "UP",
                "serverTime", LocalDateTime.now(),
                "docs", "/api/health",
                "basePaths", new String[]{
                        "/api/auth",
                        "/api/users",
                        "/api/dogs",
                        "/api/walks",
                        "/api/badges",
                        "/api/favorite-hospitals",
                        "/api/environment",
                        "/api/hospitals",
                        "/api/courses",
                        "/api/notifications",
                        "/api/push",
                        "/api/files",
                        "/api/docs"
                }
        ));
    }
}
