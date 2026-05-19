package com.daengdong.daengdong.service;

import com.daengdong.daengdong.dto.response.BadgeResponse;
import com.daengdong.daengdong.entity.*;
import com.daengdong.daengdong.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional
public class BadgeService {

    private final UserRepository userRepository;
    private final UserBadgeRepository userBadgeRepository;
    private final WalkRecordRepository walkRecordRepository;

    private static final List<BadgeRule> RULES = List.of(
            new BadgeRule("FIRST_WALK", "첫 산책", "첫 산책 기록을 완료했습니다.", stats -> stats.walkCount() >= 1),
            new BadgeRule("WALK_10", "산책 10회", "산책 기록을 10회 완료했습니다.", stats -> stats.walkCount() >= 10),
            new BadgeRule("DISTANCE_10K", "누적 10km", "누적 산책 거리가 10km를 넘었습니다.", stats -> stats.totalDistanceMeters() >= 10000),
            new BadgeRule("DISTANCE_50K", "누적 50km", "누적 산책 거리가 50km를 넘었습니다.", stats -> stats.totalDistanceMeters() >= 50000),
            new BadgeRule("LONG_WALK", "롱 워크", "한 번에 3km 이상 산책했습니다.", stats -> stats.longestDistanceMeters() >= 3000)
    );

    @Transactional(readOnly = true)
    public List<BadgeResponse> getMyBadges(Long userId) {
        return userBadgeRepository.findByUserIdOrderByEarnedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<BadgeResponse> evaluate(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("유저를 찾을 수 없습니다."));
        BadgeStats stats = loadStats(userId);

        List<UserBadge> newlyEarned = new ArrayList<>();
        for (BadgeRule rule : RULES) {
            if (rule.matches(stats) && !userBadgeRepository.existsByUserIdAndCode(userId, rule.code())) {
                newlyEarned.add(userBadgeRepository.save(UserBadge.builder()
                        .user(user)
                        .code(rule.code())
                        .name(rule.name())
                        .description(rule.description())
                        .build()));
            }
        }
        if (newlyEarned.isEmpty()) {
            return getMyBadges(userId);
        }
        return userBadgeRepository.findByUserIdOrderByEarnedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    private BadgeStats loadStats(Long userId) {
        Object[] row = walkRecordRepository.aggregateStats(userId, null, null, null);
        return new BadgeStats(
                ((Number) row[0]).longValue(),
                ((Number) row[1]).doubleValue(),
                ((Number) row[4]).doubleValue()
        );
    }

    private BadgeResponse toResponse(UserBadge badge) {
        return BadgeResponse.builder()
                .id(badge.getId())
                .code(badge.getCode())
                .name(badge.getName())
                .description(badge.getDescription())
                .earnedAt(badge.getEarnedAt())
                .build();
    }

    private record BadgeStats(long walkCount, double totalDistanceMeters, double longestDistanceMeters) {}

    private record BadgeRule(String code, String name, String description, java.util.function.Predicate<BadgeStats> predicate) {
        boolean matches(BadgeStats stats) {
            return predicate.test(stats);
        }
    }
}
