
package ru.javarush.app.task.mapper;

import org.springframework.stereotype.Component;
import ru.javarush.app.task.dto.CreateTaskRequestDTO;
import ru.javarush.app.task.dto.TaskResponseDTO;
import ru.javarush.app.task.dto.UpdateTaskRequestDTO;
import ru.javarush.app.task.entity.Task;
import ru.javarush.app.user.entity.User;

@Component
public class TaskMapper {

    public Task toEntity(CreateTaskRequestDTO dto, User user) {
        Task task = new Task();

        task.setTitle(dto.title());
        task.setDescription(dto.description());
        task.setDeadline(dto.deadline());
        task.setUser(user);

        if (dto.priority() != null) {
            task.setPriority(dto.priority());
        }

        return task;
    }

    public void updateEntity(Task task, UpdateTaskRequestDTO dto) {
        task.setTitle(dto.title());
        task.setDescription(dto.description());
        task.setDeadline(dto.deadline());

        if (dto.priority() != null) {
            task.setPriority(dto.priority());
        }
    }

    public TaskResponseDTO toResponseDTO(Task task) {
        return new TaskResponseDTO(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus(),
                task.getPriority(),
                task.getDeadline(),
                task.getCreatedAt(),
                task.getUpdatedAt()
        );
    }
}
