package ru.javarush.app.security.refresh.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.javarush.app.security.refresh.entity.RefreshToken;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository
        extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    List<RefreshToken> findAllByUserId(Long userId);

    List<RefreshToken> findAllByFamilyIdAndRevokedAtIsNullAndExpiresAtAfter(UUID familyId, LocalDateTime now);

    List<RefreshToken> findAllByUserIdAndRevokedAtIsNullAndExpiresAtAfter(Long userId, LocalDateTime now);

    @Modifying
    @Query("""
            UPDATE RefreshToken rt
            SET rt.revokedAt = :now
            WHERE rt.id = :id
              AND rt.revokedAt IS NULL
              AND rt.expiresAt > :now
            """)
    int revokeIfActive(@Param("id") Long id, @Param("now") LocalDateTime now);

    @Modifying
    @Query("""
            UPDATE RefreshToken rt
            SET rt.revokedAt = :now
            WHERE rt.familyId = :familyId
              AND rt.revokedAt IS NULL
            """)
    int revokeAllByFamilyId(@Param("familyId") UUID familyId, @Param("now") LocalDateTime now);

    @Modifying
    @Query("""
    UPDATE RefreshToken rt
    SET rt.revokedAt = :now
    WHERE rt.user.id = :userId
      AND rt.revokedAt IS NULL
      AND rt.expiresAt > :now
""")
    int revokeAllActiveByUserId(
            @Param("userId") Long userId,
            @Param("now") LocalDateTime now
    );
}