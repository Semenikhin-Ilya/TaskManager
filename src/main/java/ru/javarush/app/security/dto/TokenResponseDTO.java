
package ru.javarush.app.security.dto;

public record TokenResponseDTO(
        String accessToken,
        String tokenType,
        long expiresIn
) {

}
