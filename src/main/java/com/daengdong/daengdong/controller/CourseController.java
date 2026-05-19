package com.daengdong.daengdong.controller;

import com.daengdong.daengdong.dto.request.SavedCourseRequest;
import com.daengdong.daengdong.dto.response.*;
import com.daengdong.daengdong.security.JwtUtil;
import com.daengdong.daengdong.service.CourseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;
    private final JwtUtil jwtUtil;

    private Long userId(String auth) {
        return jwtUtil.getUserIdFromHeader(auth);
    }

    @GetMapping("/recommendations")
    public ResponseEntity<ApiResponse<List<SavedCourseResponse>>> recommend(
            @RequestParam Double lat,
            @RequestParam Double lng,
            @RequestParam(required = false) String filter) {
        return ResponseEntity.ok(ApiResponse.ok("추천 산책 코스 조회 성공", courseService.recommend(lat, lng, filter)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<SavedCourseResponse>>> getCourses(
            @RequestHeader("Authorization") String auth,
            @RequestParam(required = false) Boolean bookmarked) {
        return ResponseEntity.ok(ApiResponse.ok("저장 코스 조회 성공", courseService.getCourses(userId(auth), bookmarked)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<SavedCourseResponse>> saveCourse(
            @RequestHeader("Authorization") String auth,
            @Valid @RequestBody SavedCourseRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("코스 저장 성공", courseService.saveCourse(userId(auth), request)));
    }

    @GetMapping("/{courseId}")
    public ResponseEntity<ApiResponse<SavedCourseResponse>> getCourse(
            @RequestHeader("Authorization") String auth,
            @PathVariable Long courseId) {
        return ResponseEntity.ok(ApiResponse.ok("코스 상세 조회 성공", courseService.getCourse(userId(auth), courseId)));
    }

    @PutMapping("/{courseId}")
    public ResponseEntity<ApiResponse<SavedCourseResponse>> updateCourse(
            @RequestHeader("Authorization") String auth,
            @PathVariable Long courseId,
            @Valid @RequestBody SavedCourseRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("코스 수정 성공", courseService.updateCourse(userId(auth), courseId, request)));
    }

    @DeleteMapping("/{courseId}")
    public ResponseEntity<ApiResponse<Void>> deleteCourse(
            @RequestHeader("Authorization") String auth,
            @PathVariable Long courseId) {
        courseService.deleteCourse(userId(auth), courseId);
        return ResponseEntity.ok(ApiResponse.ok("코스 삭제 성공", null));
    }
}
