package ru.javarush.app.task.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import ru.javarush.app.task.entity.enums.TaskPriority;

import java.time.LocalDateTime;

public record CreateTaskRequestDTO(
        @NotBlank(message = "Title is required")
        @Size(max = 50, message = "Title must not exceed 50 characters")
        String title,

        @Size(max = 500, message = "Description must not exceed 500 characters")
        String description,

        TaskPriority priority,

        LocalDateTime deadline
        ) {
}
