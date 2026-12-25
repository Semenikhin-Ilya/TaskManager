
package ru.javarush.app.security.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import ru.javarush.app.security.dto.LoginRequestDTO;
import ru.javarush.app.security.dto.TokenResponseDTO;
import ru.javarush.app.security.jwt.JwtTokenProvider;
import ru.javarush.app.security.refresh.dto.RefreshTokenRotation;
import ru.javarush.app.security.refresh.RefreshTokenService;
import ru.javarush.app.user.entity.User;
import ru.javarush.app.user.repository.UserRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final long ACCESS_TOKEN_VALIDITY_MS = 900_000L;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private Authentication authentication;

    private AuthService authService;

    private User user;

    @BeforeEach
    void setUp() {
        authService = new AuthService(
                authenticationManager,
                jwtTokenProvider,
                refreshTokenService,
                userRepository,
                ACCESS_TOKEN_VALIDITY_MS
        );

        user = new User(
                "test@example.com",
                "encodedPassword"
        );
    }

    @Test
    void login_shouldReturnTokenResponse() {
        LoginRequestDTO request = new LoginRequestDTO(
                "test@example.com",
                "password"
        );

        Authentication authenticated =
                UsernamePasswordAuthenticationToken.authenticated(
                        "test@example.com",
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_USER"))
                );

        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenReturn(authenticated);

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        when(jwtTokenProvider.generateToken(
                eq("test@example.com"),
                anyList()
        )).thenReturn("access-token");

        when(refreshTokenService.createRefreshToken(user))
                .thenReturn("refresh-token");

        TokenResponseDTO response = authService.login(request);

        assertNotNull(response);
        assertEquals("access-token", response.accessToken());
        assertEquals("refresh-token", response.refreshToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(ACCESS_TOKEN_VALIDITY_MS, response.expiresIn());

        verify(authenticationManager).authenticate(any(Authentication.class));
        verify(userRepository).findByEmail("test@example.com");
        verify(refreshTokenService).createRefreshToken(user);
    }

    @Test
    void login_shouldThrowExceptionWhenUserNotFound() {
        LoginRequestDTO request = new LoginRequestDTO(
                "test@example.com",
                "password"
        );

        Authentication authenticated =
                UsernamePasswordAuthenticationToken.authenticated(
                        "test@example.com",
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_USER"))
                );

        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenReturn(authenticated);

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                RuntimeException.class,
                () -> authService.login(request)
        );

        verify(refreshTokenService, never())
                .createRefreshToken(any());
    }

    @Test
    void refresh_shouldReturnNewTokenResponse() {
        RefreshTokenRotation rotation = new RefreshTokenRotation(
                "test@example.com",
                "USER",
                "new-refresh-token"
        );

        when(refreshTokenService.rotateRefreshToken("old-refresh-token"))
                .thenReturn(rotation);

        when(jwtTokenProvider.generateToken(
                eq("test@example.com"),
                anyList()
        )).thenReturn("new-access-token");

        TokenResponseDTO response =
                authService.refresh("old-refresh-token");

        assertNotNull(response);
        assertEquals("new-access-token", response.accessToken());
        assertEquals("new-refresh-token", response.refreshToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(ACCESS_TOKEN_VALIDITY_MS, response.expiresIn());

        verify(refreshTokenService)
                .rotateRefreshToken("old-refresh-token");
    }

    @Test
    void logout_shouldRevokeRefreshToken() {
        String refreshToken = "refresh-token";

        authService.logout(refreshToken);

        verify(refreshTokenService)
                .revokeRefreshToken(refreshToken);
    }
}
