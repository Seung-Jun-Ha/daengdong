package com.daengdong.daengdong.repository;

import com.daengdong.daengdong.entity.PasswordResetToken;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    Optional<PasswordResetToken> findByToken(String token);
    void deleteByUserId(Long userId);

    @Modifying
    @Query("delete from PasswordResetToken p where p.used = true or p.expiresAt < CURRENT_TIMESTAMP")
    void deleteExpiredOrUsed();
}
