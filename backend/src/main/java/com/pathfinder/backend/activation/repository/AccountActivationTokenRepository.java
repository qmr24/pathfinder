package com.pathfinder.backend.activation.repository;

import com.pathfinder.backend.activation.entity.AccountActivationToken;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

public interface AccountActivationTokenRepository
        extends JpaRepository<AccountActivationToken, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT token
            FROM AccountActivationToken token
            WHERE token.tokenHash = :tokenHash
            """)
    Optional<AccountActivationToken> findByTokenHashForUpdate(
            @Param("tokenHash") String tokenHash
    );

    @Modifying
    @Query("""
            UPDATE AccountActivationToken token
            SET token.revokedAt = :revokedAt
            WHERE token.user.id = :userId
              AND token.usedAt IS NULL
              AND token.revokedAt IS NULL
            """)
    int revokeUnusedTokens(
            @Param("userId") UUID userId,
            @Param("revokedAt") OffsetDateTime revokedAt
    );
}
