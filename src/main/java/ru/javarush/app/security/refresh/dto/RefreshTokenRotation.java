package ru.javarush.app.security.refresh.dto;

public record RefreshTokenRotation(
        String email,
        String role,
        String refreshToken
) {
}