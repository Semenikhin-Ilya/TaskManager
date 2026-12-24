
package ru.javarush.app.task.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import ru.javarush.app.task.dto.CreateTaskRequestDTO;
import ru.javarush.app.task.dto.TaskResponseDTO;
import ru.javarush.app.task.dto.UpdateTaskRequestDTO;
import ru.javarush.app.task.entity.Task;
import ru.javarush.app.task.entity.enums.TaskPriority;
import ru.javarush.app.task.entity.enums.TaskStatus;
import ru.javarush.app.task.exception.TaskEditingNotAllowedException;
import ru.javarush.app.task.exception.TaskNotFoundException;
import ru.javarush.app.task.exception.TaskStatusTransitionException;
import ru.javarush.app.task.mapper.TaskMapper;
import ru.javarush.app.task.repository.TaskRepository;
import ru.javarush.app.user.entity.User;

import java.time.LocalDateTime;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final TaskMapper taskMapper;

    public TaskService(TaskRepository taskRepository, TaskMapper taskMapper) {
        this.taskRepository = taskRepository;
        this.taskMapper = taskMapper;
    }

    public TaskResponseDTO createTask(CreateTaskRequestDTO dto, User user) {
        Task task = taskMapper.toEntity(dto, user);

        Task savedTask = taskRepository.save(task);

        return taskMapper.toResponseDTO(savedTask);
    }

    public Page<TaskResponseDTO> getAllTasks(User user, Pageable pageable) {
        return taskRepository.findAllByUser(user, pageable).map(taskMapper::toResponseDTO);
    }

    public TaskResponseDTO getTaskById(Long taskId, User user) {
        Task task = findTaskByIdAndUser(taskId, user);

        return taskMapper.toResponseDTO(task);
    }

    public Page<TaskResponseDTO> getTasksByStatus(User user, TaskStatus status, Pageable pageable) {
        return taskRepository.findAllByUserAndStatus(user, status, pageable).map(taskMapper::toResponseDTO);
    }

    public Page<TaskResponseDTO> getTasksByPriority(User user, TaskPriority priority, Pageable pageable) {
        return taskRepository.findAllByUserAndPriority(user, priority, pageable).map(taskMapper::toResponseDTO);
    }

    public Page<TaskResponseDTO> getTasksBeforeDeadline(User user, LocalDateTime deadline, Pageable pageable) {
        return taskRepository.findAllByUserAndDeadlineBefore(user, deadline, pageable).map(taskMapper::toResponseDTO);
    }

    public TaskResponseDTO updateTask(Long taskId, UpdateTaskRequestDTO dto, User user
    ) {
        Task task = findTaskByIdAndUser(taskId, user);

        if (task.getStatus() != TaskStatus.TODO && task.getStatus() != TaskStatus.IN_PROGRESS) {
            throw new TaskEditingNotAllowedException("Task cannot be edited in its current status");
        }

        taskMapper.updateEntity(task, dto);
        Task updatedTask = taskRepository.save(task);

        return taskMapper.toResponseDTO(task);
    }

    public TaskResponseDTO updateTaskStatus(Long taskId, TaskStatus newStatus, User user) {
        Task task = findTaskByIdAndUser(taskId, user);

        if (!isStatusTransitionAllowed(task.getStatus(), newStatus)) {
            throw new TaskStatusTransitionException("Transition from " + task.getStatus() + " to " +
                    newStatus + " is not allowed");
        }

        task.setStatus(newStatus);
        Task updatedTask = taskRepository.save(task);

        return taskMapper.toResponseDTO(task);
    }

    public void deleteTask(Long taskId, User user) {
        Task task = findTaskByIdAndUser(taskId, user);

        taskRepository.delete(task);
    }

    public long getCompletedTasksCount(User user) {
        return taskRepository.countByUserAndStatus(user, TaskStatus.COMPLETED);
    }

    private Task findTaskByIdAndUser(Long taskId, User user) {
        return taskRepository.findByIdAndUser(taskId, user).orElseThrow(() -> new TaskNotFoundException("Task not found"));
    }

    private boolean isStatusTransitionAllowed(TaskStatus currentStatus, TaskStatus newStatus) {
        if (newStatus == null) {
            return false;
        }

        return switch (currentStatus) {
            case TODO -> newStatus == TaskStatus.IN_PROGRESS || newStatus == TaskStatus.CANCELLED;
            case IN_PROGRESS -> newStatus == TaskStatus.TODO || newStatus == TaskStatus.COMPLETED
                    || newStatus == TaskStatus.CANCELLED;
            case COMPLETED, CANCELLED -> false;
        };
    }
}
