package com.daengdong.daengdong.repository;

import com.daengdong.daengdong.entity.WalkSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.*;

@Repository
public interface WalkSessionRepository extends JpaRepository<WalkSession, Long> {
    Optional<WalkSession> findByIdAndUserId(Long id, Long userId);
    Optional<WalkSession> findFirstByUserIdAndStatusOrderByStartedAtDesc(Long userId, WalkSession.Status status);
    List<WalkSession> findByUserIdAndStatus(Long userId, WalkSession.Status status);
    void deleteByUserId(Long userId);
    void deleteByDogIdAndUserId(Long dogId, Long userId);
}
