package com.daengdong.daengdong.service;

import com.daengdong.daengdong.dto.request.SavedCourseRequest;
import com.daengdong.daengdong.dto.request.WalkRecordRequest;
import com.daengdong.daengdong.dto.response.SavedCourseResponse;
import com.daengdong.daengdong.dto.response.WalkRecordResponse;
import com.daengdong.daengdong.entity.Dog;
import com.daengdong.daengdong.entity.SavedCourse;
import com.daengdong.daengdong.entity.User;
import com.daengdong.daengdong.repository.DogRepository;
import com.daengdong.daengdong.repository.SavedCourseRepository;
import com.daengdong.daengdong.repository.UserRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class CourseService {

    private final SavedCourseRepository savedCourseRepository;
    private final UserRepository userRepository;
    private final DogRepository dogRepository;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;

    @Value("${python-service.url:http://localhost:8000}")
    private String pythonServiceUrl;

    // ================================================================
    // 추천 코스 - Python 서버 기반 (실패 시 Mock fallback)
    // ================================================================
    @Transactional(readOnly = true)
    public List<SavedCourseResponse> recommend(Double lat, Double lng, String filter) {
        try {
            String url = pythonServiceUrl + "/api/v1/mobile/recommendations?lat=" + lat + "&lon=" + lng;
            Map<?, ?> response = restTemplate.getForObject(url, Map.class);

            if (response != null && response.containsKey("data")) {
                Map<?, ?> data = (Map<?, ?>) response.get("data");
                List<?> recommendations = (List<?>) data.get("recommendations");
                if (recommendations != null && !recommendations.isEmpty()) {
                    log.info("Python 추천 코스 {}개 수신", recommendations.size());
                    return buildFromPython(recommendations, lat, lng);
                }
            }
        } catch (Exception e) {
            log.warn("Python 추천 API 실패, Mock 사용: {}", e.getMessage());
        }
        return mockRecommendations(lat, lng);
    }

    // ================================================================
    // 저장 코스 CRUD
    // ================================================================
    @Transactional(readOnly = true)
    public List<SavedCourseResponse> getCourses(Long userId, Boolean bookmarked) {
        List<SavedCourse> courses = Boolean.TRUE.equals(bookmarked)
                ? savedCourseRepository.findByUserIdAndBookmarkedTrueOrderByCreatedAtDesc(userId)
                : savedCourseRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return courses.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public SavedCourseResponse getCourse(Long userId, Long courseId) {
        return toResponse(findOwned(userId, courseId));
    }

    public SavedCourseResponse saveCourse(Long userId, SavedCourseRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("유저를 찾을 수 없습니다."));
        Dog dog = request.getDogId() != null
                ? dogRepository.findByIdAndUserId(request.getDogId(), userId)
                        .orElseThrow(() -> new IllegalArgumentException("강아지를 찾을 수 없습니다."))
                : null;
        SavedCourse course = savedCourseRepository.save(SavedCourse.builder()
                .user(user)
                .dog(dog)
                .name(request.getName())
                .distanceMeters(request.getDistanceMeters())
                .shadeScore(request.getShadeScore())
                .safetyScore(request.getSafetyScore())
                .crowdLevel(request.getCrowdLevel())
                .bookmarked(Boolean.TRUE.equals(request.getBookmarked()))
                .courseJson(toJson(request.getCourse()))
                .build());
        return toResponse(course);
    }

    public SavedCourseResponse updateCourse(Long userId, Long courseId, SavedCourseRequest request) {
        SavedCourse course = findOwned(userId, courseId);
        course.setName(request.getName());
        course.setDistanceMeters(request.getDistanceMeters());
        course.setShadeScore(request.getShadeScore());
        course.setSafetyScore(request.getSafetyScore());
        course.setCrowdLevel(request.getCrowdLevel());
        course.setBookmarked(Boolean.TRUE.equals(request.getBookmarked()));
        course.setCourseJson(toJson(request.getCourse()));
        return toResponse(course);
    }

    public void deleteCourse(Long userId, Long courseId) {
        savedCourseRepository.delete(findOwned(userId, courseId));
    }

    // ================================================================
    // Private - Python 응답 파싱
    // ================================================================
    @SuppressWarnings("unchecked")
    private List<SavedCourseResponse> buildFromPython(List<?> recommendations, double originLat, double originLng) {
        List<SavedCourseResponse> result = new ArrayList<>();
        for (Object item : recommendations) {
            try {
                Map<String, Object> rec = (Map<String, Object>) item;
                String name = (String) rec.getOrDefault("name", "추천 코스");
                Number dist = (Number) rec.get("distance_from_me_km");
                double distanceMeters = dist != null ? dist.doubleValue() * 1000 * 2 : 1000.0;

                Map<String, Object> center = (Map<String, Object>) rec.get("center");
                double destLat = center != null ? ((Number) center.get("lat")).doubleValue() : originLat;
                double destLng = center != null ? ((Number) center.get("lon")).doubleValue() : originLng;

                double midLat = (originLat + destLat) / 2.0;
                double midLng = (originLng + destLng) / 2.0;

                List<WalkRecordResponse.CoursePointResponse> points = List.of(
                        point(originLat, originLng, "출발"),
                        point(midLat, midLng, null),
                        point(destLat, destLng, name),
                        point(midLat, midLng, null),
                        point(originLat, originLng, "도착")
                );

                result.add(SavedCourseResponse.builder()
                        .name(name)
                        .distanceMeters(Math.round(distanceMeters * 10.0) / 10.0)
                        .bookmarked(false)
                        .course(points)
                        .source("PYTHON")
                        .build());
            } catch (Exception e) {
                log.warn("추천 코스 파싱 실패: {}", e.getMessage());
            }
        }
        return result;
    }

    // ================================================================
    // Private - Mock (Python 서버 꺼져 있을 때 fallback)
    // ================================================================
    private List<SavedCourseResponse> mockRecommendations(double lat, double lng) {
        return List.of(
                buildMock("그늘 많은 코스", lat + 0.003, lng + 0.002, 1250.0),
                buildMock("사람 적은 코스", lat - 0.002, lng + 0.003, 980.0),
                buildMock("지면 온도 낮은 코스", lat + 0.002, lng - 0.003, 1430.0)
        );
    }

    private SavedCourseResponse buildMock(String name, double destLat, double destLng, double distance) {
        return SavedCourseResponse.builder()
                .name(name)
                .distanceMeters(distance)
                .bookmarked(false)
                .course(List.of(
                        point(destLat - 0.001, destLng - 0.001, "출발"),
                        point(destLat, destLng, name),
                        point(destLat - 0.001, destLng - 0.001, "도착")
                ))
                .source("MOCK")
                .build();
    }

    // ================================================================
    // Private - 공통 유틸
    // ================================================================
    private WalkRecordResponse.CoursePointResponse point(double lat, double lng, String note) {
        return WalkRecordResponse.CoursePointResponse.builder()
                .lat(Math.round(lat * 1_000_000.0) / 1_000_000.0)
                .lng(Math.round(lng * 1_000_000.0) / 1_000_000.0)
                .recordedAt(LocalDateTime.now())
                .note(note)
                .build();
    }

    private SavedCourse findOwned(Long userId, Long courseId) {
        return savedCourseRepository.findByIdAndUserId(courseId, userId)
                .orElseThrow(() -> new IllegalArgumentException("저장된 코스를 찾을 수 없습니다."));
    }

    private SavedCourseResponse toResponse(SavedCourse course) {
        return SavedCourseResponse.builder()
                .id(course.getId())
                .dogId(course.getDog() != null ? course.getDog().getId() : null)
                .dogName(course.getDog() != null ? course.getDog().getName() : null)
                .name(course.getName())
                .distanceMeters(course.getDistanceMeters())
                .shadeScore(course.getShadeScore())
                .safetyScore(course.getSafetyScore())
                .crowdLevel(course.getCrowdLevel())
                .bookmarked(course.isBookmarked())
                .course(fromJson(course.getCourseJson()))
                .createdAt(course.getCreatedAt())
                .source("SAVED")
                .build();
    }

    private String toJson(List<WalkRecordRequest.CoursePointRequest> points) {
        try {
            return objectMapper.writeValueAsString(points == null ? List.of() : points);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("코스 정보를 저장할 수 없습니다.");
        }
    }

    private List<WalkRecordResponse.CoursePointResponse> fromJson(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            return List.of();
        }
    }
}