package com.daengdong.daengdong.repository;

import com.daengdong.daengdong.entity.FavoriteHospital;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface FavoriteHospitalRepository extends JpaRepository<FavoriteHospital, Long> {
    List<FavoriteHospital> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<FavoriteHospital> findByIdAndUserId(Long id, Long userId);
    void deleteByUserId(Long userId);
}
