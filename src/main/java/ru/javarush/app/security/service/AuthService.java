
package ru.javarush.app.security.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import ru.javarush.app.security.dto.LoginRequestDTO;
import ru.javarush.app.security.dto.TokenResponseDTO;
import ru.javarush.app.security.jwt.JwtTokenProvider;

import java.util.List;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final long accessTokenValidityMs;

    public AuthService(AuthenticationManager authenticationManager, JwtTokenProvider jwtTokenProvider,
            @Value("${jwt.access-token-validity-ms:900000}") long accessTokenValidityMs) {
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
        this.accessTokenValidityMs = accessTokenValidityMs;
    }

    public TokenResponseDTO login(LoginRequestDTO dto) {

        Authentication authentication = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(
                dto.email(), dto.password()));

        List<String> roles = authentication.getAuthorities()
                .stream()
                .map(authority -> authority.getAuthority())
                .toList();

        String accessToken = jwtTokenProvider.generateToken(authentication.getName(), roles);

        return new TokenResponseDTO(accessToken, "Bearer", accessTokenValidityMs);
    }
}
