package com.daengdong.daengdong.controller;

import com.daengdong.daengdong.dto.request.*;
import com.daengdong.daengdong.dto.response.*;
import com.daengdong.daengdong.security.JwtUtil;
import com.daengdong.daengdong.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final JwtUtil jwtUtil;

    private Long userId(String authHeader) {
        return jwtUtil.getUserIdFromHeader(authHeader);
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> getMe(@RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(ApiResponse.ok("조회 성공", userService.getMyInfo(userId(auth))));
    }

    @PutMapping("/me/profile")
    public ResponseEntity<ApiResponse<UserResponse>> updateProfile(
            @RequestHeader("Authorization") String auth,
            @Valid @RequestBody UserProfileUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("프로필 수정 성공", userService.updateProfile(userId(auth), request)));
    }

    @PutMapping("/me/profile-image")
    public ResponseEntity<ApiResponse<UserResponse>> updateProfileImage(
            @RequestHeader("Authorization") String auth,
            @RequestBody ProfileImageUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("프로필 사진 수정 성공", userService.updateProfileImage(userId(auth), request)));
    }

    @PutMapping("/me/nickname")
    public ResponseEntity<ApiResponse<UserResponse>> updateNickname(
            @RequestHeader("Authorization") String auth,
            @Valid @RequestBody NicknameUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("닉네임 변경 성공", userService.updateNickname(userId(auth), request)));
    }

    @PutMapping("/me/primary-dog/{dogId}")
    public ResponseEntity<ApiResponse<UserResponse>> updatePrimaryDog(
            @RequestHeader("Authorization") String auth,
            @PathVariable Long dogId) {
        return ResponseEntity.ok(ApiResponse.ok("대표 강아지 변경 성공", userService.updatePrimaryDog(userId(auth), dogId)));
    }

    @PutMapping("/me/password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @RequestHeader("Authorization") String auth,
            @Valid @RequestBody PasswordChangeRequest request) {
        userService.changePassword(userId(auth), request);
        return ResponseEntity.ok(ApiResponse.ok("비밀번호 변경 성공", null));
    }

    @DeleteMapping("/me")
    public ResponseEntity<ApiResponse<Void>> deleteMe(@RequestHeader("Authorization") String auth) {
        userService.deleteMe(userId(auth));
        return ResponseEntity.ok(ApiResponse.ok("회원 탈퇴 성공", null));
    }
}
