package com.daengdong.daengdong.repository;

import com.daengdong.daengdong.entity.EmailVerificationToken;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface EmailVerificationTokenRepository extends JpaRepository<EmailVerificationToken, Long> {
    Optional<EmailVerificationToken> findByToken(String token);
    void deleteByUserId(Long userId);

    @Modifying
    @Query("delete from EmailVerificationToken e where e.used = true or e.expiresAt < CURRENT_TIMESTAMP")
    void deleteExpiredOrUsed();
}
