package ru.javarush.app.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdatePasswordRequest(
        @NotBlank(message = "The email field must not be empty.")
        @Email(message = "The email address must be correct.")
        String email,

        @NotBlank(message = "The password field must not be empty.")
        String currentPassword,

        @NotBlank(message = "The password field must not be empty.")
        @Size(min = 8, message = "The password must be at least 8 characters long.")
        String newPassword) {
}
