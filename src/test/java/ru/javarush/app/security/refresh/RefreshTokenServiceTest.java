
package ru.javarush.app.security.refresh;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;

import ru.javarush.app.security.refresh.dto.RefreshTokenRotation;
import ru.javarush.app.security.refresh.entity.RefreshToken;
import ru.javarush.app.security.refresh.exception.InvalidRefreshTokenException;
import ru.javarush.app.security.refresh.repository.RefreshTokenRepository;
import ru.javarush.app.user.entity.User;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private PlatformTransactionManager transactionManager;

    @Mock
    private TransactionStatus transactionStatus;

    private RefreshTokenService refreshTokenService;

    private User user;

    @BeforeEach
    void setUp() {
        refreshTokenService = new RefreshTokenService(
                refreshTokenRepository,
                transactionManager,
                2_592_000_000L
        );

        user = new User(
                "test@example.com",
                "encodedPassword"
        );
    }

    @Test
    void createRefreshToken_shouldSaveTokenAndReturnRawToken() {
        String rawToken = refreshTokenService.createRefreshToken(user);

        assertNotNull(rawToken);
        assertFalse(rawToken.isBlank());

        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void rotateRefreshToken_shouldReturnNewToken() {
        String rawToken = "valid-refresh-token";
        UUID familyId = UUID.randomUUID();

        RefreshToken currentToken = mock(RefreshToken.class);

        when(refreshTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(currentToken));

        when(currentToken.getRevokedAt()).thenReturn(null);
        when(currentToken.getExpiresAt())
                .thenReturn(LocalDateTime.now().plusDays(1));
        when(currentToken.getId()).thenReturn(1L);
        when(currentToken.getFamilyId()).thenReturn(familyId);
        when(currentToken.getUser()).thenReturn(user);

        when(refreshTokenRepository.revokeIfActive(
                eq(1L), any(LocalDateTime.class)
        )).thenReturn(1);

        RefreshTokenRotation result =
                refreshTokenService.rotateRefreshToken(rawToken);

        assertNotNull(result);
        assertEquals("test@example.com", result.email());
        assertEquals(user.getRole().name(), result.role());
        assertNotNull(result.refreshToken());
        assertNotEquals(rawToken, result.refreshToken());

        verify(refreshTokenRepository).save(any(RefreshToken.class));
        verify(refreshTokenRepository).revokeIfActive(
                eq(1L), any(LocalDateTime.class)
        );
    }

    @Test
    void rotateRefreshToken_shouldThrowExceptionWhenTokenNotFound() {
        when(refreshTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.empty());

        assertThrows(
                InvalidRefreshTokenException.class,
                () -> refreshTokenService.rotateRefreshToken("unknown-token")
        );

        verify(refreshTokenRepository, never())
                .save(any(RefreshToken.class));
    }

    @Test
    void rotateRefreshToken_shouldThrowExceptionWhenTokenExpired() {
        RefreshToken token = mock(RefreshToken.class);

        when(refreshTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(token));

        when(token.getRevokedAt()).thenReturn(null);
        when(token.getExpiresAt())
                .thenReturn(LocalDateTime.now().minusDays(1));

        assertThrows(
                InvalidRefreshTokenException.class,
                () -> refreshTokenService.rotateRefreshToken("expired-token")
        );

        verify(refreshTokenRepository, never())
                .save(any(RefreshToken.class));
    }

    @Test
    void rotateRefreshToken_shouldRevokeFamilyWhenTokenAlreadyRevoked() {
        UUID familyId = UUID.randomUUID();

        RefreshToken token = mock(RefreshToken.class);

        when(refreshTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(token));

        when(token.getRevokedAt())
                .thenReturn(LocalDateTime.now().minusMinutes(5));

        when(token.getFamilyId()).thenReturn(familyId);

        assertThrows(
                InvalidRefreshTokenException.class,
                () -> refreshTokenService.rotateRefreshToken("reused-token")
        );

        verify(refreshTokenRepository).revokeAllByFamilyId(
                eq(familyId), any(LocalDateTime.class)
        );

        verify(refreshTokenRepository, never())
                .save(any(RefreshToken.class));
    }

    @Test
    void rotateRefreshToken_shouldRevokeFamilyWhenConditionalUpdateFails() {
        UUID familyId = UUID.randomUUID();

        RefreshToken token = mock(RefreshToken.class);

        when(refreshTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(token));

        when(token.getRevokedAt()).thenReturn(null);
        when(token.getExpiresAt())
                .thenReturn(LocalDateTime.now().plusDays(1));
        when(token.getId()).thenReturn(1L);
        when(token.getFamilyId()).thenReturn(familyId);

        when(refreshTokenRepository.revokeIfActive(
                eq(1L), any(LocalDateTime.class)
        )).thenReturn(0);

        assertThrows(
                InvalidRefreshTokenException.class,
                () -> refreshTokenService.rotateRefreshToken("reused-token")
        );

        verify(refreshTokenRepository).revokeAllByFamilyId(
                eq(familyId), any(LocalDateTime.class)
        );

        verify(refreshTokenRepository, never())
                .save(any(RefreshToken.class));
    }

    @Test
    void revokeAllUserTokens_shouldRevokeActiveTokens() {
        Long userId = 1L;

        refreshTokenService.revokeAllUserTokens(userId);

        verify(refreshTokenRepository).revokeAllActiveByUserId(
                eq(userId), any(LocalDateTime.class)
        );
    }
}
