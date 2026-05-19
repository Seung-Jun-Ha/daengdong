package com.daengdong.daengdong.controller;

import com.daengdong.daengdong.dto.response.*;
import com.daengdong.daengdong.security.JwtUtil;
import com.daengdong.daengdong.service.BadgeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/badges")
@RequiredArgsConstructor
public class BadgeController {

    private final BadgeService badgeService;
    private final JwtUtil jwtUtil;

    private Long userId(String authHeader) {
        return jwtUtil.getUserIdFromHeader(authHeader);
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<List<BadgeResponse>>> getMyBadges(
            @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(ApiResponse.ok("뱃지 조회 성공", badgeService.getMyBadges(userId(auth))));
    }

    @PostMapping("/evaluate")
    public ResponseEntity<ApiResponse<List<BadgeResponse>>> evaluate(
            @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(ApiResponse.ok("뱃지 평가 성공", badgeService.evaluate(userId(auth))));
    }
}
