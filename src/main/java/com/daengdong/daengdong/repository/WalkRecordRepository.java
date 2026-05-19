package com.daengdong.daengdong.repository;

import com.daengdong.daengdong.entity.WalkRecord;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface WalkRecordRepository extends JpaRepository<WalkRecord, Long> {

    Optional<WalkRecord> findByIdAndUserId(Long id, Long userId);

    List<WalkRecord> findByUserIdOrderByStartedAtDesc(Long userId);

    List<WalkRecord> findByUserIdAndDogIdOrderByStartedAtDesc(Long userId, Long dogId);

    List<WalkRecord> findByUserIdAndBookmarkedTrueOrderByStartedAtDesc(Long userId);
    void deleteByDogIdAndUserId(Long dogId, Long userId);
    void deleteByUserId(Long userId);

    @Query("""
            select w from WalkRecord w
            where w.user.id = :userId
              and (:dogId is null or w.dog.id = :dogId)
              and (:bookmarked is null or w.bookmarked = :bookmarked)
              and (:from is null or w.startedAt >= :from)
              and (:to is null or w.startedAt <= :to)
            """)
    Page<WalkRecord> searchPage(
            @Param("userId") Long userId,
            @Param("dogId") Long dogId,
            @Param("bookmarked") Boolean bookmarked,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            Pageable pageable);

    @Query("""
            select w from WalkRecord w
            where w.user.id = :userId
              and (:dogId is null or w.dog.id = :dogId)
              and (:bookmarked is null or w.bookmarked = :bookmarked)
              and (:from is null or w.startedAt >= :from)
              and (:to is null or w.startedAt <= :to)
            order by w.startedAt desc
            """)
    List<WalkRecord> search(
            @Param("userId") Long userId,
            @Param("dogId") Long dogId,
            @Param("bookmarked") Boolean bookmarked,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    @Query("""
            select count(w), coalesce(sum(w.distanceMeters), 0), coalesce(sum(w.durationSeconds), 0),
                   coalesce(avg(w.score), 0), coalesce(max(w.distanceMeters), 0)
            from WalkRecord w
            where w.user.id = :userId
              and (:dogId is null or w.dog.id = :dogId)
              and (:from is null or w.startedAt >= :from)
              and (:to is null or w.startedAt <= :to)
            """)
    Object[] aggregateStats(
            @Param("userId") Long userId,
            @Param("dogId") Long dogId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);
}
