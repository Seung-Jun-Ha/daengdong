package com.daengdong.daengdong.controller;

import com.daengdong.daengdong.dto.response.ApiResponse;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/docs")
public class ApiDocsController {

    @GetMapping
    public ApiResponse<Map<String, Object>> docs() {
        return openapi();
    }

    @GetMapping("/openapi")
    public ApiResponse<Map<String, Object>> openapi() {
        Map<String, Object> spec = new LinkedHashMap<>();
        spec.put("title", "댕동여지도 API");
        spec.put("version", "0.0.1");
        spec.put("authHeader", "Authorization: Bearer {accessToken}");
        spec.put("groups", Map.of(
                "auth", List.of("POST /api/auth/signup", "POST /api/auth/login", "POST /api/auth/refresh"),
                "users", List.of("GET /api/users/me", "PUT /api/users/me/profile", "PUT /api/users/me/password"),
                "dogs", List.of("GET /api/dogs", "POST /api/dogs", "GET /api/dogs/{dogId}/tags"),
                "walks", List.of("POST /api/walks", "POST /api/walks/sessions", "GET /api/walks/page", "GET /api/walks/stats"),
                "environment", List.of("GET /api/environment/weather", "GET /api/environment/ground-temperature", "GET /api/hospitals/nearby"),
                "courses", List.of("GET /api/courses/recommendations", "POST /api/courses", "GET /api/courses"),
                "notifications", List.of("GET /api/notifications/settings", "PUT /api/notifications/settings", "POST /api/push/devices")
        ));
        return ApiResponse.ok("API 문서 조회 성공", spec);
    }
}
