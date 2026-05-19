package com.daengdong.daengdong.repository;

import com.daengdong.daengdong.entity.UserBadge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserBadgeRepository extends JpaRepository<UserBadge, Long> {
    List<UserBadge> findByUserIdOrderByEarnedAtDesc(Long userId);
    Optional<UserBadge> findByUserIdAndCode(Long userId, String code);
    boolean existsByUserIdAndCode(Long userId, String code);
    void deleteByUserId(Long userId);
}
