package com.daengdong.daengdong.controller;

import com.daengdong.daengdong.dto.request.FavoriteHospitalRequest;
import com.daengdong.daengdong.dto.response.*;
import com.daengdong.daengdong.security.JwtUtil;
import com.daengdong.daengdong.service.FavoriteHospitalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/favorite-hospitals")
@RequiredArgsConstructor
public class FavoriteHospitalController {

    private final FavoriteHospitalService favoriteHospitalService;
    private final JwtUtil jwtUtil;

    private Long userId(String authHeader) {
        return jwtUtil.getUserIdFromHeader(authHeader);
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<FavoriteHospitalResponse>>> getFavorites(
            @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(ApiResponse.ok("즐겨찾기 병원 조회 성공", favoriteHospitalService.getFavorites(userId(auth))));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<FavoriteHospitalResponse>> addFavorite(
            @RequestHeader("Authorization") String auth,
            @Valid @RequestBody FavoriteHospitalRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("즐겨찾기 병원 추가 성공", favoriteHospitalService.addFavorite(userId(auth), request)));
    }

    @PutMapping("/{hospitalId}")
    public ResponseEntity<ApiResponse<FavoriteHospitalResponse>> updateFavorite(
            @RequestHeader("Authorization") String auth,
            @PathVariable Long hospitalId,
            @Valid @RequestBody FavoriteHospitalRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("즐겨찾기 병원 수정 성공",
                favoriteHospitalService.updateFavorite(userId(auth), hospitalId, request)));
    }

    @DeleteMapping("/{hospitalId}")
    public ResponseEntity<ApiResponse<Void>> deleteFavorite(
            @RequestHeader("Authorization") String auth,
            @PathVariable Long hospitalId) {
        favoriteHospitalService.deleteFavorite(userId(auth), hospitalId);
        return ResponseEntity.ok(ApiResponse.ok("즐겨찾기 병원 삭제 성공", null));
    }
}
