
package ru.javarush.app.security.refresh.dto;

import jakarta.validation.constraints.NotBlank;

public record RefreshTokenRequest(

        @NotBlank(message = "Refresh token must not be empty.")
        String refreshToken

) {
}
