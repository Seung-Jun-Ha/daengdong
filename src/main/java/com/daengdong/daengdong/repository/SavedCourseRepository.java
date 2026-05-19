package com.daengdong.daengdong.repository;

import com.daengdong.daengdong.entity.SavedCourse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.*;

@Repository
public interface SavedCourseRepository extends JpaRepository<SavedCourse, Long> {
    List<SavedCourse> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<SavedCourse> findByUserIdAndBookmarkedTrueOrderByCreatedAtDesc(Long userId);
    Optional<SavedCourse> findByIdAndUserId(Long id, Long userId);
    void deleteByUserId(Long userId);
}
