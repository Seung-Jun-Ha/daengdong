package com.daengdong.daengdong.repository;

import com.daengdong.daengdong.entity.WalkPosition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface WalkPositionRepository extends JpaRepository<WalkPosition, Long> {
    List<WalkPosition> findBySessionIdOrderByRecordedAtAsc(Long sessionId);
    void deleteBySessionId(Long sessionId);
    void deleteBySessionUserId(Long userId);
    void deleteBySessionDogId(Long dogId);
}
