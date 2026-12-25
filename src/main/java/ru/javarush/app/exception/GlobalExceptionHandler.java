package ru.javarush.app.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ru.javarush.app.exception.dto.ErrorResponseDTO;
import ru.javarush.app.task.exception.TaskAccessDeniedException;
import ru.javarush.app.task.exception.TaskEditingNotAllowedException;
import ru.javarush.app.task.exception.TaskNotFoundException;
import ru.javarush.app.task.exception.TaskStatusTransitionException;
import ru.javarush.app.user.exception.EmailAlreadyExistsException;
import ru.javarush.app.user.exception.InvalidCurrentPasswordException;
import ru.javarush.app.user.exception.UserNotFoundException;

import java.time.Instant;
import java.util.stream.Collectors;



@RestControllerAdvice
public class GlobalExceptionHandler {

    private ErrorResponseDTO createErrorResponseDTO(HttpStatus status, String message, HttpServletRequest request) {
        return new ErrorResponseDTO(status.value(), status.getReasonPhrase(), message,
                Instant.now(), request.getRequestURI());
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ErrorResponseDTO handleException(Exception exception, HttpServletRequest request) {
        return createErrorResponseDTO(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error has occurred on the server.", request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponseDTO handleMethodArgumentNotValidException(MethodArgumentNotValidException exception, HttpServletRequest request) {
        String message = exception.getBindingResult().getFieldErrors()
                .stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return createErrorResponseDTO(HttpStatus.BAD_REQUEST, message, request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponseDTO handleHttpMessageNotReadableException(HttpMessageNotReadableException exception, HttpServletRequest request) {
        return createErrorResponseDTO(HttpStatus.BAD_REQUEST, "Invalid request body. Check JSON format and field types.", request);
    }

    @ExceptionHandler(EmailAlreadyExistsException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponseDTO handleEmailAlreadyExistsException(EmailAlreadyExistsException exception, HttpServletRequest request) {
        return createErrorResponseDTO(HttpStatus.CONFLICT, exception.getMessage(), request);
    }

    @ExceptionHandler(InvalidCurrentPasswordException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponseDTO handleInvalidCurrentPasswordException(InvalidCurrentPasswordException exception, HttpServletRequest request) {
        return createErrorResponseDTO(HttpStatus.BAD_REQUEST, exception.getMessage(), request);
    }

    @ExceptionHandler(UserNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponseDTO handleUserNotFoundException(UserNotFoundException exception, HttpServletRequest request) {
        return createErrorResponseDTO(HttpStatus.NOT_FOUND, exception.getMessage(), request);
    }

    @ExceptionHandler(TaskNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponseDTO handleTaskNotFoundException(TaskNotFoundException exception, HttpServletRequest request) {
        return createErrorResponseDTO(HttpStatus.NOT_FOUND, exception.getMessage(), request);
    }

    @ExceptionHandler(TaskEditingNotAllowedException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponseDTO handleTaskEditingNotAllowedException(TaskEditingNotAllowedException exception, HttpServletRequest request) {
        return createErrorResponseDTO(HttpStatus.CONFLICT, exception.getMessage(), request);
    }

    @ExceptionHandler(TaskStatusTransitionException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponseDTO handleTaskStatusTransitionException(TaskStatusTransitionException exception, HttpServletRequest request) {
        return createErrorResponseDTO(HttpStatus.CONFLICT, exception.getMessage(), request);
    }

    @ExceptionHandler(TaskAccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ErrorResponseDTO handleTaskAccessDeniedException(TaskAccessDeniedException exception, HttpServletRequest request) {
        return createErrorResponseDTO(HttpStatus.FORBIDDEN, exception.getMessage(), request);
    }

    @ExceptionHandler(AuthenticationException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ErrorResponseDTO handleAuthenticationException(
            AuthenticationException exception,
            HttpServletRequest request
    ) {
        return createErrorResponseDTO(
                HttpStatus.UNAUTHORIZED,
                "Invalid email or password.",
                request
        );
    }

}
