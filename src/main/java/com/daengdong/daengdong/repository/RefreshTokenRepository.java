package com.daengdong.daengdong.repository;

import com.daengdong.daengdong.entity.RefreshToken;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    Optional<RefreshToken> findByToken(String token);
    void deleteByUserId(Long userId);

    @Modifying
    @Query("delete from RefreshToken r where r.revoked = true or r.expiresAt < CURRENT_TIMESTAMP")
    void deleteExpiredOrRevoked();
}
