package com.daengdong.daengdong.controller;

import com.daengdong.daengdong.dto.request.*;
import com.daengdong.daengdong.dto.response.*;
import com.daengdong.daengdong.security.JwtUtil;
import com.daengdong.daengdong.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final JwtUtil jwtUtil;

    @PostMapping("/signup")
    public ResponseEntity<ApiResponse<AuthResponse>> signup(@Valid @RequestBody SignupRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("회원가입 성공", authService.signup(request)));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("로그인 성공", authService.login(request)));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("토큰 재발급 성공", authService.refresh(request)));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(@Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(request);
        return ResponseEntity.ok(ApiResponse.ok("로그아웃 성공", null));
    }

    @PostMapping("/find-username")
    public ResponseEntity<ApiResponse<FindUsernameResponse>> findUsername(
            @Valid @RequestBody FindUsernameRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("아이디 찾기 성공", authService.findUsername(request)));
    }

    @PostMapping("/password/reset-request")
    public ResponseEntity<ApiResponse<PasswordResetResponse>> requestPasswordReset(
            @Valid @RequestBody PasswordResetRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("비밀번호 재설정 토큰 발급 성공", authService.requestPasswordReset(request)));
    }

    @PostMapping("/password/reset")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @Valid @RequestBody PasswordResetConfirmRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.ok(ApiResponse.ok("비밀번호 재설정 성공", null));
    }

    @PostMapping("/email/verification-request")
    public ResponseEntity<ApiResponse<EmailTokenResponse>> requestEmailVerification(
            @RequestHeader("Authorization") String authHeader) {
        return ResponseEntity.ok(ApiResponse.ok("이메일 인증 토큰 발급 성공",
                authService.requestEmailVerification(jwtUtil.getUserIdFromHeader(authHeader))));
    }

    @PostMapping("/email/verify")
    public ResponseEntity<ApiResponse<Void>> verifyEmail(@Valid @RequestBody EmailVerificationRequest request) {
        authService.verifyEmail(request);
        return ResponseEntity.ok(ApiResponse.ok("이메일 인증 성공", null));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> getMyInfo(
            @RequestHeader("Authorization") String authHeader) {
        Long userId = jwtUtil.getUserIdFromHeader(authHeader);
        return ResponseEntity.ok(ApiResponse.ok("조회 성공", authService.getMyInfo(userId)));
    }

    @GetMapping("/check-username")
    public ResponseEntity<ApiResponse<Boolean>> checkUsername(@RequestParam String username) {
        boolean exists = authService.isUsernameTaken(username);
        return ResponseEntity.ok(ApiResponse.ok(
                exists ? "이미 사용 중인 아이디입니다" : "사용 가능한 아이디입니다", !exists));
    }

    @GetMapping("/check-email")
    public ResponseEntity<ApiResponse<Boolean>> checkEmail(@RequestParam String email) {
        boolean exists = authService.isEmailTaken(email);
        return ResponseEntity.ok(ApiResponse.ok(
                exists ? "이미 사용 중인 이메일입니다" : "사용 가능한 이메일입니다", !exists));
    }

    @GetMapping("/check-nickname")
    public ResponseEntity<ApiResponse<Boolean>> checkNickname(@RequestParam String nickname) {
        boolean exists = authService.isNicknameTaken(nickname);
        return ResponseEntity.ok(ApiResponse.ok(
                exists ? "이미 사용 중인 닉네임입니다" : "사용 가능한 닉네임입니다", !exists));
    }
}
