package com.daengdong.daengdong.controller;

import com.daengdong.daengdong.dto.request.*;
import com.daengdong.daengdong.dto.response.*;
import com.daengdong.daengdong.security.JwtUtil;
import com.daengdong.daengdong.service.WalkRecordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/walks")
@RequiredArgsConstructor
public class WalkRecordController {

    private final WalkRecordService walkRecordService;
    private final JwtUtil jwtUtil;

    private Long userId(String authHeader) {
        return jwtUtil.getUserIdFromHeader(authHeader);
    }

    @PostMapping
    public ResponseEntity<ApiResponse<WalkRecordResponse>> create(
            @RequestHeader("Authorization") String auth,
            @Valid @RequestBody WalkRecordRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("산책 기록 저장 성공", walkRecordService.create(userId(auth), request)));
    }

    @PostMapping("/sessions")
    public ResponseEntity<ApiResponse<WalkSessionResponse>> startSession(
            @RequestHeader("Authorization") String auth,
            @Valid @RequestBody WalkStartRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("산책 시작 성공", walkRecordService.startSession(userId(auth), request)));
    }

    @GetMapping("/sessions/active")
    public ResponseEntity<ApiResponse<WalkSessionResponse>> getActiveSession(
            @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(ApiResponse.ok("진행 중인 산책 조회 성공", walkRecordService.getActiveSession(userId(auth))));
    }

    @PostMapping("/sessions/{sessionId}/positions")
    public ResponseEntity<ApiResponse<WalkSessionResponse>> addPosition(
            @RequestHeader("Authorization") String auth,
            @PathVariable Long sessionId,
            @Valid @RequestBody WalkPositionRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("산책 위치 저장 성공",
                walkRecordService.addPosition(userId(auth), sessionId, request)));
    }

    @PostMapping("/sessions/{sessionId}/end")
    public ResponseEntity<ApiResponse<WalkRecordResponse>> endSession(
            @RequestHeader("Authorization") String auth,
            @PathVariable Long sessionId,
            @RequestBody WalkEndRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("산책 종료 성공",
                walkRecordService.endSession(userId(auth), sessionId, request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<WalkRecordResponse>>> getWalks(
            @RequestHeader("Authorization") String auth,
            @RequestParam(required = false) Long dogId,
            @RequestParam(required = false) Boolean bookmarked,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.ok("산책 기록 목록 조회 성공",
                walkRecordService.search(userId(auth), dogId, bookmarked, from, to)));
    }

    @GetMapping("/page")
    public ResponseEntity<ApiResponse<PageResponse<WalkRecordResponse>>> getWalksPage(
            @RequestHeader("Authorization") String auth,
            @RequestParam(required = false) Long dogId,
            @RequestParam(required = false) Boolean bookmarked,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "startedAt") String sort,
            @RequestParam(defaultValue = "desc") String direction) {
        return ResponseEntity.ok(ApiResponse.ok("산책 기록 페이지 조회 성공",
                walkRecordService.searchPage(userId(auth), dogId, bookmarked, from, to, page, size, sort, direction)));
    }

    @GetMapping("/bookmarked")
    public ResponseEntity<ApiResponse<List<WalkRecordResponse>>> getBookmarked(
            @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(ApiResponse.ok("북마크 산책 기록 조회 성공", walkRecordService.getBookmarked(userId(auth))));
    }

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<WalkStatsResponse>> getStats(
            @RequestHeader("Authorization") String auth,
            @RequestParam(required = false) Long dogId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.ok("산책 통계 조회 성공", walkRecordService.getStats(userId(auth), dogId, from, to)));
    }

    @GetMapping("/{walkId}")
    public ResponseEntity<ApiResponse<WalkRecordResponse>> getOne(
            @RequestHeader("Authorization") String auth,
            @PathVariable Long walkId) {
        return ResponseEntity.ok(ApiResponse.ok("산책 기록 조회 성공", walkRecordService.getOne(userId(auth), walkId)));
    }

    @PatchMapping("/{walkId}/bookmark")
    public ResponseEntity<ApiResponse<WalkRecordResponse>> updateBookmark(
            @RequestHeader("Authorization") String auth,
            @PathVariable Long walkId,
            @RequestBody BookmarkRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("북마크 변경 성공",
                walkRecordService.updateBookmark(userId(auth), walkId, request)));
    }

    @PutMapping("/{walkId}")
    public ResponseEntity<ApiResponse<WalkRecordResponse>> update(
            @RequestHeader("Authorization") String auth,
            @PathVariable Long walkId,
            @RequestBody WalkRecordUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("산책 기록 수정 성공",
                walkRecordService.update(userId(auth), walkId, request)));
    }

    @DeleteMapping("/{walkId}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @RequestHeader("Authorization") String auth,
            @PathVariable Long walkId) {
        walkRecordService.delete(userId(auth), walkId);
        return ResponseEntity.ok(ApiResponse.ok("산책 기록 삭제 성공", null));
    }
}
