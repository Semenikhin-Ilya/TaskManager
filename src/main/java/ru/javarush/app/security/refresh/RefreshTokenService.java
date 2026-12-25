
package ru.javarush.app.security.refresh;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import ru.javarush.app.security.refresh.dto.RefreshTokenRotation;
import ru.javarush.app.security.refresh.entity.RefreshToken;
import ru.javarush.app.security.refresh.exception.InvalidRefreshTokenException;
import ru.javarush.app.security.refresh.repository.RefreshTokenRepository;
import ru.javarush.app.user.entity.User;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final RefreshTokenRepository refreshTokenRepository;
    private final TransactionTemplate transactionTemplate;
    private final long refreshTokenValidityMs;

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            PlatformTransactionManager transactionManager,
            @Value("${jwt.refresh-token-validity-ms}") long refreshTokenValidityMs
    ) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.refreshTokenValidityMs = refreshTokenValidityMs;
    }

    public String createRefreshToken(User user) {
        String rawToken = generateToken();

        RefreshToken refreshToken = new RefreshToken(
                user,
                hashToken(rawToken),
                UUID.randomUUID(),
                calculateExpirationTime(LocalDateTime.now())
        );

        refreshTokenRepository.save(refreshToken);

        return rawToken;
    }

    public RefreshTokenRotation rotateRefreshToken(String rawToken) {

        if (rawToken == null || rawToken.isBlank()) {
            throw new InvalidRefreshTokenException("Invalid refresh token");
        }

        RotationResult result = transactionTemplate.execute(status -> {

            LocalDateTime now = LocalDateTime.now();
            String tokenHash = hashToken(rawToken);

            RefreshToken currentToken = refreshTokenRepository
                    .findByTokenHash(tokenHash)
                    .orElse(null);

            if (currentToken == null) {
                return RotationResult.invalid();
            }

            if (currentToken.getRevokedAt() != null) {
                refreshTokenRepository.revokeAllByFamilyId(
                        currentToken.getFamilyId(),
                        now
                );

                return RotationResult.reusedResult();
            }

            if (!currentToken.getExpiresAt().isAfter(now)) {
                return RotationResult.invalid();
            }

            int updated = refreshTokenRepository.revokeIfActive(
                    currentToken.getId(),
                    now
            );

            if (updated != 1) {
                refreshTokenRepository.revokeAllByFamilyId(
                        currentToken.getFamilyId(),
                        now
                );

                return RotationResult.reusedResult();
            }

            // Получаем необходимые данные пользователя
            // внутри открытой транзакции.
            User user = currentToken.getUser();

            String email = user.getEmail();
            String role = user.getRole().name();

            String newRawToken = generateToken();

            RefreshToken newToken = new RefreshToken(
                    user,
                    hashToken(newRawToken),
                    currentToken.getFamilyId(),
                    calculateExpirationTime(now)
            );

            refreshTokenRepository.save(newToken);

            return RotationResult.success(
                    email,
                    role,
                    newRawToken
            );
        });

        if (result == null) {
            throw new InvalidRefreshTokenException(
                    "Invalid or expired refresh token"
            );
        }

        if (result.reused()) {
            throw new InvalidRefreshTokenException(
                    "Refresh token reuse detected"
            );
        }

        if (!result.success()) {
            throw new InvalidRefreshTokenException(
                    "Invalid or expired refresh token"
            );
        }

        return new RefreshTokenRotation(
                result.email(),
                result.role(),
                result.refreshToken()
        );
    }

    public void revokeAllUserTokens(Long userId) {
        LocalDateTime now = LocalDateTime.now();

        transactionTemplate.executeWithoutResult(status ->
                refreshTokenRepository.revokeAllActiveByUserId(userId, now)
        );
    }

    private String generateToken() {
        byte[] randomBytes = new byte[32];

        SECURE_RANDOM.nextBytes(randomBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 algorithm is not available",
                    exception
            );
        }
    }

    private LocalDateTime calculateExpirationTime(LocalDateTime now) {
        return now.plusNanos(refreshTokenValidityMs * 1_000_000);
    }

    private record RotationResult(
            String email,
            String role,
            String refreshToken,
            boolean success,
            boolean reused
    ) {

        static RotationResult success(
                String email,
                String role,
                String token
        ) {
            return new RotationResult(
                    email,
                    role,
                    token,
                    true,
                    false
            );
        }

        static RotationResult invalid() {
            return new RotationResult(
                    null,
                    null,
                    null,
                    false,
                    false
            );
        }

        static RotationResult reusedResult() {
            return new RotationResult(
                    null,
                    null,
                    null,
                    false,
                    true
            );
        }
    }

    public void revokeRefreshToken(String rawToken) {

        if (rawToken == null || rawToken.isBlank()) {
            return;
        }

        transactionTemplate.executeWithoutResult(status -> {

            LocalDateTime now = LocalDateTime.now();
            String tokenHash = hashToken(rawToken);

            refreshTokenRepository.findByTokenHash(tokenHash)
                    .ifPresent(token ->
                            refreshTokenRepository.revokeIfActive(
                                    token.getId(),
                                    now
                            )
                    );
        });
    }
}
