package com.daengdong.daengdong.repository;

import com.daengdong.daengdong.entity.PushDeviceToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.*;

@Repository
public interface PushDeviceTokenRepository extends JpaRepository<PushDeviceToken, Long> {
    List<PushDeviceToken> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<PushDeviceToken> findByIdAndUserId(Long id, Long userId);
    Optional<PushDeviceToken> findByUserIdAndDeviceToken(Long userId, String deviceToken);
    void deleteByUserId(Long userId);
}
