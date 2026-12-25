
package ru.javarush.app.security.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import ru.javarush.app.security.dto.LoginRequestDTO;
import ru.javarush.app.security.dto.TokenResponseDTO;
import ru.javarush.app.security.jwt.JwtTokenProvider;
import ru.javarush.app.security.refresh.dto.RefreshTokenRotation;
import ru.javarush.app.security.refresh.RefreshTokenService;
import ru.javarush.app.user.entity.User;
import ru.javarush.app.user.repository.UserRepository;

import java.util.List;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;
    private final UserRepository userRepository;
    private final long accessTokenValidityMs;

    public AuthService(
            AuthenticationManager authenticationManager,
            JwtTokenProvider jwtTokenProvider,
            RefreshTokenService refreshTokenService,
            UserRepository userRepository,
            @Value("${jwt.access-token-validity-ms:900000}")
            long accessTokenValidityMs
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
        this.refreshTokenService = refreshTokenService;
        this.userRepository = userRepository;
        this.accessTokenValidityMs = accessTokenValidityMs;
    }

    public TokenResponseDTO login(LoginRequestDTO dto) {

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        dto.email(),
                        dto.password()
                )
        );

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new UsernameNotFoundException("User not found")
                );

        List<String> roles = authentication.getAuthorities()
                .stream()
                .map(authority -> authority.getAuthority())
                .toList();

        String accessToken = jwtTokenProvider.generateToken(
                authentication.getName(),
                roles
        );

        String refreshToken = refreshTokenService.createRefreshToken(user);

        return new TokenResponseDTO(
                accessToken,
                refreshToken,
                "Bearer",
                accessTokenValidityMs
        );
    }

    public TokenResponseDTO refresh(String rawRefreshToken) {

        RefreshTokenRotation rotation =
                refreshTokenService.rotateRefreshToken(rawRefreshToken);

        List<String> roles = List.of(
                "ROLE_" + rotation.role()
        );

        String accessToken = jwtTokenProvider.generateToken(
                rotation.email(),
                roles
        );

        return new TokenResponseDTO(
                accessToken,
                rotation.refreshToken(),
                "Bearer",
                accessTokenValidityMs
        );
    }

    public void logout(String rawRefreshToken) {
        refreshTokenService.revokeRefreshToken(rawRefreshToken);
    }
}
