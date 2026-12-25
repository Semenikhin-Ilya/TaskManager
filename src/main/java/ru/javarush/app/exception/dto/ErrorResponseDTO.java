package ru.javarush.app.exception.dto;

import org.springframework.http.HttpStatus;

import java.time.Instant;

public record ErrorResponseDTO(int status, String error, String message, Instant timestamp, String path) {
}
