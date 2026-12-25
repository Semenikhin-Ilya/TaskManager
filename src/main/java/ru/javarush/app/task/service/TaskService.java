
package ru.javarush.app.task.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import ru.javarush.app.task.dto.CreateTaskRequestDTO;
import ru.javarush.app.task.dto.TaskResponseDTO;
import ru.javarush.app.task.dto.UpdateTaskRequestDTO;
import ru.javarush.app.task.entity.Task;
import ru.javarush.app.task.entity.enums.TaskPriority;
import ru.javarush.app.task.entity.enums.TaskStatus;
import ru.javarush.app.task.exception.TaskAccessDeniedException;
import ru.javarush.app.task.exception.TaskEditingNotAllowedException;
import ru.javarush.app.task.exception.TaskNotFoundException;
import ru.javarush.app.task.exception.TaskStatusTransitionException;
import ru.javarush.app.task.mapper.TaskMapper;
import ru.javarush.app.task.repository.TaskRepository;
import ru.javarush.app.user.entity.User;
import ru.javarush.app.user.entity.UserRole;
import ru.javarush.app.user.exception.UserNotFoundException;
import ru.javarush.app.user.repository.UserRepository;

import java.time.LocalDateTime;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final TaskMapper taskMapper;
    private final UserRepository userRepository;

    private final Counter tasksCreatedCounter;
    private final Counter tasksCompletedCounter;

    public TaskService(
            TaskRepository taskRepository,
            TaskMapper taskMapper,
            UserRepository userRepository,
            MeterRegistry meterRegistry
    ) {
        this.taskRepository = taskRepository;
        this.taskMapper = taskMapper;
        this.userRepository = userRepository;

        this.tasksCreatedCounter = meterRegistry.counter("tasks.created");
        this.tasksCompletedCounter = meterRegistry.counter("tasks.completed");
    }

    public TaskResponseDTO createTask(CreateTaskRequestDTO dto, User requester) {
        return createTask(dto, requester, null);
    }

    public TaskResponseDTO createTask(
            CreateTaskRequestDTO dto,
            User requester,
            Long ownerId
    ) {
        User owner = requester;

        if (ownerId != null) {
            requireAdmin(requester);

            owner = userRepository.findById(ownerId)
                    .orElseThrow(() -> new UserNotFoundException("User not found"));
        }

        Task task = taskMapper.toEntity(dto, owner);
        Task savedTask = taskRepository.save(task);

        tasksCreatedCounter.increment();

        return taskMapper.toResponseDTO(savedTask);
    }

    public Page<TaskResponseDTO> searchTasks(
            User requester,
            Long ownerId,
            TaskStatus status,
            TaskPriority priority,
            LocalDateTime deadlineBefore,
            Pageable pageable
    ) {
        if (ownerId != null) {
            requireAdmin(requester);

            if (!userRepository.existsById(ownerId)) {
                throw new UserNotFoundException("User not found");
            }
        }

        Specification<Task> specification =
                (root, query, cb) -> cb.conjunction();

        if (!isAdmin(requester)) {
            specification = specification.and((root, query, cb) ->
                    cb.equal(root.get("user").get("id"), requester.getId()));
        } else if (ownerId != null) {
            specification = specification.and((root, query, cb) ->
                    cb.equal(root.get("user").get("id"), ownerId));
        }

        if (status != null) {
            specification = specification.and((root, query, cb) ->
                    cb.equal(root.get("status"), status));
        }

        if (priority != null) {
            specification = specification.and((root, query, cb) ->
                    cb.equal(root.get("priority"), priority));
        }

        if (deadlineBefore != null) {
            specification = specification.and((root, query, cb) ->
                    cb.lessThan(root.get("deadline"), deadlineBefore));
        }

        return taskRepository.findAll(specification, pageable)
                .map(taskMapper::toResponseDTO);
    }

    public Page<TaskResponseDTO> getTasksForUser(
            Long userId,
            User requester,
            Pageable pageable
    ) {
        requireAdmin(requester);

        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException("User not found");
        }

        return taskRepository.findAllByUserId(userId, pageable)
                .map(taskMapper::toResponseDTO);
    }

    public TaskResponseDTO getTaskById(Long taskId, User requester) {
        Task task = findAccessibleTask(taskId, requester);
        return taskMapper.toResponseDTO(task);
    }

    public TaskResponseDTO updateTask(
            Long taskId,
            UpdateTaskRequestDTO dto,
            User requester
    ) {
        Task task = findAccessibleTask(taskId, requester);

        if (task.getStatus() != TaskStatus.TODO
                && task.getStatus() != TaskStatus.IN_PROGRESS) {
            throw new TaskEditingNotAllowedException(
                    "Task cannot be edited in its current status"
            );
        }

        taskMapper.updateEntity(task, dto);

        Task updatedTask = taskRepository.save(task);

        return taskMapper.toResponseDTO(updatedTask);
    }

    public TaskResponseDTO updateTaskStatus(
            Long taskId,
            TaskStatus newStatus,
            User requester
    ) {
        Task task = findAccessibleTask(taskId, requester);

        if (!isStatusTransitionAllowed(task.getStatus(), newStatus)) {
            throw new TaskStatusTransitionException(
                    "Transition from " + task.getStatus()
                            + " to " + newStatus + " is not allowed"
            );
        }

        task.setStatus(newStatus);

        Task updatedTask = taskRepository.save(task);

        if (newStatus == TaskStatus.COMPLETED) {
            tasksCompletedCounter.increment();
        }

        return taskMapper.toResponseDTO(updatedTask);
    }

    public void deleteTask(Long taskId, User requester) {
        Task task = findAccessibleTask(taskId, requester);
        taskRepository.delete(task);
    }

    public long getCompletedTasksCount(User user) {
        return taskRepository.countByUserAndStatus(
                user,
                TaskStatus.COMPLETED
        );
    }

    private Task findAccessibleTask(Long taskId, User requester) {
        if (isAdmin(requester)) {
            return taskRepository.findById(taskId)
                    .orElseThrow(() ->
                            new TaskNotFoundException("Task not found"));
        }

        return taskRepository.findByIdAndUser(taskId, requester)
                .orElseThrow(() ->
                        new TaskNotFoundException("Task not found"));
    }

    private boolean isAdmin(User user) {
        return user.getRole() == UserRole.ADMIN;
    }

    private void requireAdmin(User user) {
        if (!isAdmin(user)) {
            throw new TaskAccessDeniedException(
                    "Administrator role is required"
            );
        }
    }

    private boolean isStatusTransitionAllowed(
            TaskStatus currentStatus,
            TaskStatus newStatus
    ) {
        if (newStatus == null) {
            return false;
        }

        return switch (currentStatus) {
            case TODO ->
                    newStatus == TaskStatus.IN_PROGRESS
                            || newStatus == TaskStatus.CANCELLED;

            case IN_PROGRESS ->
                    newStatus == TaskStatus.TODO
                            || newStatus == TaskStatus.COMPLETED
                            || newStatus == TaskStatus.CANCELLED;

            case COMPLETED, CANCELLED -> false;
        };
    }
}
