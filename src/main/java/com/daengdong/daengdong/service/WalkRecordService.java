package com.daengdong.daengdong.service;

import com.daengdong.daengdong.dto.request.*;
import com.daengdong.daengdong.dto.response.*;
import com.daengdong.daengdong.entity.*;
import com.daengdong.daengdong.repository.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class WalkRecordService {

    private final WalkRecordRepository walkRecordRepository;
    private final UserRepository userRepository;
    private final DogRepository dogRepository;
    private final WalkSessionRepository walkSessionRepository;
    private final WalkPositionRepository walkPositionRepository;
    private final ObjectMapper objectMapper;
    private final BadgeService badgeService;

    public WalkRecordResponse create(Long userId, WalkRecordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("유저를 찾을 수 없습니다."));
        Dog dog = dogRepository.findByIdAndUserId(request.getDogId(), userId)
                .orElseThrow(() -> new IllegalArgumentException("강아지를 찾을 수 없습니다."));

        if (request.getEndedAt().isBefore(request.getStartedAt())) {
            throw new IllegalArgumentException("산책 종료 시간은 시작 시간보다 늦어야 합니다.");
        }

        WalkRecordRequest.WeatherRequest weather = request.getWeather();
        WalkRecord walk = WalkRecord.builder()
                .user(user)
                .dog(dog)
                .startedAt(request.getStartedAt())
                .endedAt(request.getEndedAt())
                .durationSeconds(resolveDuration(request))
                .distanceMeters(request.getDistanceMeters() != null ? request.getDistanceMeters() : 0.0)
                .score(request.getScore())
                .courseName(request.getCourseName())
                .memo(request.getMemo())
                .bookmarked(Boolean.TRUE.equals(request.getBookmarked()))
                .temperature(weather != null ? weather.getTemperature() : null)
                .humidity(weather != null ? weather.getHumidity() : null)
                .fineDust(weather != null ? weather.getFineDust() : null)
                .groundTemperature(weather != null ? weather.getGroundTemperature() : null)
                .windSpeed(weather != null ? weather.getWindSpeed() : null)
                .weatherDescription(weather != null ? weather.getDescription() : null)
                .courseJson(toJson(request.getCourse()))
                .build();

        WalkRecordResponse response = toResponse(walkRecordRepository.save(walk));
        badgeService.evaluate(userId);
        return response;
    }

    public WalkSessionResponse startSession(Long userId, WalkStartRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("유저를 찾을 수 없습니다."));
        Dog dog = dogRepository.findByIdAndUserId(request.getDogId(), userId)
                .orElseThrow(() -> new IllegalArgumentException("강아지를 찾을 수 없습니다."));

        walkSessionRepository.findByUserIdAndStatus(userId, WalkSession.Status.ACTIVE)
                .forEach(session -> session.setStatus(WalkSession.Status.ENDED));

        WalkSession session = walkSessionRepository.save(WalkSession.builder()
                .user(user)
                .dog(dog)
                .startedAt(request.getStartedAt() != null ? request.getStartedAt() : LocalDateTime.now())
                .courseName(request.getCourseName())
                .startLat(request.getStartLat())
                .startLng(request.getStartLng())
                .build());

        if (request.getStartLat() != null && request.getStartLng() != null) {
            walkPositionRepository.save(WalkPosition.builder()
                    .session(session)
                    .lat(request.getStartLat())
                    .lng(request.getStartLng())
                    .recordedAt(session.getStartedAt())
                    .note("START")
                    .build());
        }
        return toSessionResponse(session);
    }

    @Transactional(readOnly = true)
    public WalkSessionResponse getActiveSession(Long userId) {
        return walkSessionRepository.findFirstByUserIdAndStatusOrderByStartedAtDesc(userId, WalkSession.Status.ACTIVE)
                .map(this::toSessionResponse)
                .orElse(null);
    }

    public WalkSessionResponse addPosition(Long userId, Long sessionId, WalkPositionRequest request) {
        WalkSession session = findOwnedSession(userId, sessionId);
        if (session.getStatus() != WalkSession.Status.ACTIVE) {
            throw new IllegalArgumentException("이미 종료된 산책 세션입니다.");
        }
        walkPositionRepository.save(WalkPosition.builder()
                .session(session)
                .lat(request.getLat())
                .lng(request.getLng())
                .recordedAt(request.getRecordedAt() != null ? request.getRecordedAt() : LocalDateTime.now())
                .distanceFromPreviousMeters(request.getDistanceFromPreviousMeters())
                .groundTemperature(request.getGroundTemperature())
                .note(request.getNote())
                .build());
        return toSessionResponse(session);
    }

    public WalkRecordResponse endSession(Long userId, Long sessionId, WalkEndRequest request) {
        WalkSession session = findOwnedSession(userId, sessionId);
        if (session.getStatus() != WalkSession.Status.ACTIVE) {
            throw new IllegalArgumentException("이미 종료된 산책 세션입니다.");
        }

        LocalDateTime endedAt = request.getEndedAt() != null ? request.getEndedAt() : LocalDateTime.now();
        List<WalkPosition> positions = walkPositionRepository.findBySessionIdOrderByRecordedAtAsc(sessionId);
        List<WalkRecordRequest.CoursePointRequest> course = positions.stream()
                .map(this::toCoursePointRequest)
                .toList();

        WalkRecordRequest recordRequest = new WalkRecordRequest();
        recordRequest.setDogId(session.getDog().getId());
        recordRequest.setStartedAt(session.getStartedAt());
        recordRequest.setEndedAt(endedAt);
        recordRequest.setDurationSeconds(Duration.between(session.getStartedAt(), endedAt).getSeconds());
        recordRequest.setDistanceMeters(request.getDistanceMeters() != null
                ? request.getDistanceMeters()
                : positions.stream().map(WalkPosition::getDistanceFromPreviousMeters).filter(v -> v != null).mapToDouble(Double::doubleValue).sum());
        recordRequest.setScore(request.getScore());
        recordRequest.setCourseName(session.getCourseName());
        recordRequest.setMemo(request.getMemo());
        recordRequest.setBookmarked(request.getBookmarked());
        recordRequest.setWeather(request.getWeather());
        recordRequest.setCourse(course);

        session.setStatus(WalkSession.Status.ENDED);
        return create(userId, recordRequest);
    }

    @Transactional(readOnly = true)
    public List<WalkRecordResponse> search(Long userId, Long dogId, Boolean bookmarked, LocalDate from, LocalDate to) {
        LocalDateTime fromDateTime = from != null ? from.atStartOfDay() : null;
        LocalDateTime toDateTime = to != null ? to.plusDays(1).atStartOfDay().minusNanos(1) : null;
        return walkRecordRepository.search(userId, dogId, bookmarked, fromDateTime, toDateTime).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<WalkRecordResponse> searchPage(Long userId, Long dogId, Boolean bookmarked, LocalDate from, LocalDate to,
                                                       int page, int size, String sort, String direction) {
        LocalDateTime fromDateTime = from != null ? from.atStartOfDay() : null;
        LocalDateTime toDateTime = to != null ? to.plusDays(1).atStartOfDay().minusNanos(1) : null;
        Sort.Direction sortDirection = "asc".equalsIgnoreCase(direction) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(sortDirection, toSortField(sort)));
        Page<WalkRecordResponse> responsePage = walkRecordRepository
                .searchPage(userId, dogId, bookmarked, fromDateTime, toDateTime, pageable)
                .map(this::toResponse);
        return PageResponse.from(responsePage);
    }

    @Transactional(readOnly = true)
    public List<WalkRecordResponse> getDogWalks(Long userId, Long dogId) {
        dogRepository.findByIdAndUserId(dogId, userId)
                .orElseThrow(() -> new IllegalArgumentException("강아지를 찾을 수 없습니다."));
        return walkRecordRepository.findByUserIdAndDogIdOrderByStartedAtDesc(userId, dogId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<WalkRecordResponse> getBookmarked(Long userId) {
        return walkRecordRepository.findByUserIdAndBookmarkedTrueOrderByStartedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public WalkRecordResponse getOne(Long userId, Long walkId) {
        return toResponse(findOwnedWalk(userId, walkId));
    }

    public WalkRecordResponse updateBookmark(Long userId, Long walkId, BookmarkRequest request) {
        WalkRecord walk = findOwnedWalk(userId, walkId);
        boolean bookmarked = request.getBookmarked() != null ? request.getBookmarked() : !walk.isBookmarked();
        walk.setBookmarked(bookmarked);
        return toResponse(walk);
    }

    public WalkRecordResponse update(Long userId, Long walkId, WalkRecordUpdateRequest request) {
        WalkRecord walk = findOwnedWalk(userId, walkId);
        if (request.getStartedAt() != null) walk.setStartedAt(request.getStartedAt());
        if (request.getEndedAt() != null) walk.setEndedAt(request.getEndedAt());
        if (walk.getEndedAt().isBefore(walk.getStartedAt())) {
            throw new IllegalArgumentException("산책 종료 시간은 시작 시간보다 늦어야 합니다.");
        }
        if (request.getDurationSeconds() != null) {
            walk.setDurationSeconds(request.getDurationSeconds());
        } else if (request.getStartedAt() != null || request.getEndedAt() != null) {
            walk.setDurationSeconds(Duration.between(walk.getStartedAt(), walk.getEndedAt()).getSeconds());
        }
        if (request.getDistanceMeters() != null) walk.setDistanceMeters(request.getDistanceMeters());
        if (request.getScore() != null) walk.setScore(request.getScore());
        if (request.getCourseName() != null) walk.setCourseName(request.getCourseName());
        if (request.getMemo() != null) walk.setMemo(request.getMemo());
        if (request.getBookmarked() != null) walk.setBookmarked(request.getBookmarked());
        if (request.getWeather() != null) applyWeather(walk, request.getWeather());
        if (request.getCourse() != null) walk.setCourseJson(toJson(request.getCourse()));
        return toResponse(walk);
    }

    public void delete(Long userId, Long walkId) {
        walkRecordRepository.delete(findOwnedWalk(userId, walkId));
    }

    @Transactional(readOnly = true)
    public WalkStatsResponse getStats(Long userId, Long dogId, LocalDate from, LocalDate to) {
        if (dogId != null) {
            dogRepository.findByIdAndUserId(dogId, userId)
                    .orElseThrow(() -> new IllegalArgumentException("강아지를 찾을 수 없습니다."));
        }
        LocalDateTime fromDateTime = from != null ? from.atStartOfDay() : null;
        LocalDateTime toDateTime = to != null ? to.plusDays(1).atStartOfDay().minusNanos(1) : null;
        Object[] row = walkRecordRepository.aggregateStats(userId, dogId, fromDateTime, toDateTime);
        return WalkStatsResponse.builder()
                .walkCount(((Number) row[0]).longValue())
                .totalDistanceMeters(((Number) row[1]).doubleValue())
                .totalDurationSeconds(((Number) row[2]).longValue())
                .averageScore(((Number) row[3]).doubleValue())
                .longestDistanceMeters(((Number) row[4]).doubleValue())
                .build();
    }

    private WalkRecord findOwnedWalk(Long userId, Long walkId) {
        return walkRecordRepository.findByIdAndUserId(walkId, userId)
                .orElseThrow(() -> new IllegalArgumentException("산책 기록을 찾을 수 없습니다."));
    }

    private WalkSession findOwnedSession(Long userId, Long sessionId) {
        return walkSessionRepository.findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new IllegalArgumentException("산책 세션을 찾을 수 없습니다."));
    }

    private Long resolveDuration(WalkRecordRequest request) {
        if (request.getDurationSeconds() != null) {
            return request.getDurationSeconds();
        }
        return Duration.between(request.getStartedAt(), request.getEndedAt()).getSeconds();
    }

    private String toJson(List<WalkRecordRequest.CoursePointRequest> course) {
        if (course == null) {
            return "[]";
        }
        try {
            return objectMapper.writeValueAsString(course);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("산책 코스 정보를 저장할 수 없습니다.");
        }
    }

    private List<WalkRecordResponse.CoursePointResponse> fromJson(String courseJson) {
        if (courseJson == null || courseJson.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(courseJson, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            return List.of();
        }
    }

    private WalkRecordRequest.CoursePointRequest toCoursePointRequest(WalkPosition position) {
        WalkRecordRequest.CoursePointRequest point = new WalkRecordRequest.CoursePointRequest();
        point.setLat(position.getLat());
        point.setLng(position.getLng());
        point.setRecordedAt(position.getRecordedAt());
        point.setGroundTemperature(position.getGroundTemperature());
        point.setNote(position.getNote());
        return point;
    }

    private WalkRecordResponse.CoursePointResponse toCoursePointResponse(WalkPosition position) {
        return WalkRecordResponse.CoursePointResponse.builder()
                .lat(position.getLat())
                .lng(position.getLng())
                .recordedAt(position.getRecordedAt())
                .groundTemperature(position.getGroundTemperature())
                .note(position.getNote())
                .build();
    }

    private WalkSessionResponse toSessionResponse(WalkSession session) {
        return WalkSessionResponse.builder()
                .id(session.getId())
                .dogId(session.getDog().getId())
                .dogName(session.getDog().getName())
                .startedAt(session.getStartedAt())
                .courseName(session.getCourseName())
                .startLat(session.getStartLat())
                .startLng(session.getStartLng())
                .status(session.getStatus().name())
                .positions(walkPositionRepository.findBySessionIdOrderByRecordedAtAsc(session.getId()).stream()
                        .map(this::toCoursePointResponse)
                        .toList())
                .build();
    }

    private void applyWeather(WalkRecord walk, WalkRecordRequest.WeatherRequest weather) {
        walk.setTemperature(weather.getTemperature());
        walk.setHumidity(weather.getHumidity());
        walk.setFineDust(weather.getFineDust());
        walk.setGroundTemperature(weather.getGroundTemperature());
        walk.setWindSpeed(weather.getWindSpeed());
        walk.setWeatherDescription(weather.getDescription());
    }

    private String toSortField(String sort) {
        return switch (sort == null ? "" : sort) {
            case "distance", "distanceMeters" -> "distanceMeters";
            case "score" -> "score";
            case "duration", "durationSeconds" -> "durationSeconds";
            case "createdAt" -> "createdAt";
            default -> "startedAt";
        };
    }

    private WalkRecordResponse toResponse(WalkRecord walk) {
        return WalkRecordResponse.builder()
                .id(walk.getId())
                .dogId(walk.getDog().getId())
                .dogName(walk.getDog().getName())
                .startedAt(walk.getStartedAt())
                .endedAt(walk.getEndedAt())
                .durationSeconds(walk.getDurationSeconds())
                .distanceMeters(walk.getDistanceMeters())
                .score(walk.getScore())
                .courseName(walk.getCourseName())
                .memo(walk.getMemo())
                .bookmarked(walk.isBookmarked())
                .weather(WalkRecordResponse.WeatherResponse.builder()
                        .temperature(walk.getTemperature())
                        .humidity(walk.getHumidity())
                        .fineDust(walk.getFineDust())
                        .groundTemperature(walk.getGroundTemperature())
                        .windSpeed(walk.getWindSpeed())
                        .description(walk.getWeatherDescription())
                        .build())
                .course(fromJson(walk.getCourseJson()))
                .createdAt(walk.getCreatedAt())
                .build();
    }
}
