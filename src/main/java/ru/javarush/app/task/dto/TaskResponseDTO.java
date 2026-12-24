
package ru.javarush.app.task.dto;

import ru.javarush.app.task.entity.enums.TaskPriority;
import ru.javarush.app.task.entity.enums.TaskStatus;

import java.time.LocalDateTime;

public record TaskResponseDTO(
        Long id,
        String title,
        String description,
        TaskStatus status,
        TaskPriority priority,
        LocalDateTime deadline,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
