package com.daengdong.daengdong.controller;

import com.daengdong.daengdong.dto.request.*;
import com.daengdong.daengdong.dto.response.*;
import com.daengdong.daengdong.security.JwtUtil;
import com.daengdong.daengdong.service.DogService;
import com.daengdong.daengdong.service.DogTagService;
import com.daengdong.daengdong.service.WalkRecordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/dogs")
@RequiredArgsConstructor
public class DogController {

    private final DogService dogService;
    private final DogTagService dogTagService;
    private final WalkRecordService walkRecordService;
    private final JwtUtil jwtUtil;

    private Long extractUserId(String authHeader) {
        return jwtUtil.getUserIdFromHeader(authHeader);
    }

    @PostMapping
    public ResponseEntity<ApiResponse<DogResponse>> addDog(
            @RequestHeader("Authorization") String auth,
            @Valid @RequestBody DogRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("강아지 등록 성공", dogService.addDog(extractUserId(auth), request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<DogResponse>>> getMyDogs(
            @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(ApiResponse.ok("조회 성공", dogService.getMyDogs(extractUserId(auth))));
    }

    @GetMapping("/{dogId}")
    public ResponseEntity<ApiResponse<DogResponse>> getDog(
            @RequestHeader("Authorization") String auth, @PathVariable Long dogId) {
        return ResponseEntity.ok(ApiResponse.ok("조회 성공", dogService.getDog(extractUserId(auth), dogId)));
    }

    @PutMapping("/{dogId}")
    public ResponseEntity<ApiResponse<DogResponse>> updateDog(
            @RequestHeader("Authorization") String auth,
            @PathVariable Long dogId,
            @Valid @RequestBody DogRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("수정 성공", dogService.updateDog(extractUserId(auth), dogId, request)));
    }

    @DeleteMapping("/{dogId}")
    public ResponseEntity<ApiResponse<Void>> deleteDog(
            @RequestHeader("Authorization") String auth, @PathVariable Long dogId) {
        dogService.deleteDog(extractUserId(auth), dogId);
        return ResponseEntity.ok(ApiResponse.ok("삭제 성공", null));
    }

    @GetMapping("/{dogId}/walks")
    public ResponseEntity<ApiResponse<List<WalkRecordResponse>>> getDogWalks(
            @RequestHeader("Authorization") String auth, @PathVariable Long dogId) {
        return ResponseEntity.ok(ApiResponse.ok("강아지별 산책 기록 조회 성공",
                walkRecordService.getDogWalks(extractUserId(auth), dogId)));
    }

    @GetMapping("/{dogId}/tags")
    public ResponseEntity<ApiResponse<List<DogTagResponse>>> getTags(
            @RequestHeader("Authorization") String auth, @PathVariable Long dogId) {
        return ResponseEntity.ok(ApiResponse.ok("태그 조회 성공", dogTagService.getTags(extractUserId(auth), dogId)));
    }

    @PostMapping("/{dogId}/tags")
    public ResponseEntity<ApiResponse<DogTagResponse>> addTag(
            @RequestHeader("Authorization") String auth,
            @PathVariable Long dogId,
            @Valid @RequestBody DogTagRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("태그 추가 성공", dogTagService.addTag(extractUserId(auth), dogId, request)));
    }

    @PutMapping("/{dogId}/tags/{tagId}")
    public ResponseEntity<ApiResponse<DogTagResponse>> updateTag(
            @RequestHeader("Authorization") String auth,
            @PathVariable Long dogId,
            @PathVariable Long tagId,
            @Valid @RequestBody DogTagRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("태그 수정 성공", dogTagService.updateTag(extractUserId(auth), dogId, tagId, request)));
    }

    @DeleteMapping("/{dogId}/tags/{tagId}")
    public ResponseEntity<ApiResponse<Void>> deleteTag(
            @RequestHeader("Authorization") String auth,
            @PathVariable Long dogId,
            @PathVariable Long tagId) {
        dogTagService.deleteTag(extractUserId(auth), dogId, tagId);
        return ResponseEntity.ok(ApiResponse.ok("태그 삭제 성공", null));
    }
}
