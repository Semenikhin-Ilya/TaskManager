
package ru.javarush.app.task.controller;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import ru.javarush.app.task.dto.CreateTaskRequestDTO;
import ru.javarush.app.task.dto.TaskResponseDTO;
import ru.javarush.app.task.dto.UpdateTaskRequestDTO;
import ru.javarush.app.task.entity.enums.TaskPriority;
import ru.javarush.app.task.entity.enums.TaskStatus;
import ru.javarush.app.task.service.TaskService;
import ru.javarush.app.user.entity.User;
import ru.javarush.app.user.exception.UserNotFoundException;
import ru.javarush.app.user.repository.UserRepository;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/v1/tasks")
public class TaskController {

    private final TaskService taskService;
    private final UserRepository userRepository;

    public TaskController(TaskService taskService, UserRepository userRepository) {
        this.taskService = taskService;
        this.userRepository = userRepository;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponseDTO createTask(@RequestHeader("X-User-Id") Long userId, @Valid @RequestBody CreateTaskRequestDTO dto) {
        User user = findUserById(userId);

        return taskService.createTask(dto, user);
    }

    @GetMapping
    public Page<TaskResponseDTO> getAllTasks(@RequestHeader("X-User-Id") Long userId,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "10") int size,
                                             @RequestParam(required = false) TaskStatus status,
                                             @RequestParam(required = false) TaskPriority priority,
                                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime deadlineBefore) {
        User user = findUserById(userId);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        if (status != null) {
            return taskService.getTasksByStatus(user, status, pageable);
        }

        if (priority != null) {
            return taskService.getTasksByPriority(user, priority, pageable);
        }

        if (deadlineBefore != null) {
            return taskService.getTasksBeforeDeadline(user, deadlineBefore, pageable);
        }

        return taskService.getAllTasks(user, pageable);
    }

    @GetMapping("/{id}")
    public TaskResponseDTO getTaskById(@PathVariable Long id, @RequestHeader("X-User-Id") Long userId) {
        User user = findUserById(userId);

        return taskService.getTaskById(id, user);
    }

    @PutMapping("/{id}")
    public TaskResponseDTO updateTask(@PathVariable Long id, @RequestHeader("X-User-Id") Long userId,
                                      @Valid @RequestBody UpdateTaskRequestDTO dto) {
        User user = findUserById(userId);

        return taskService.updateTask(id, dto, user);
    }

    @PatchMapping("/{id}/status")
    public TaskResponseDTO updateTaskStatus(@PathVariable Long id, @RequestHeader("X-User-Id") Long userId,
                                            @RequestParam TaskStatus status) {
        User user = findUserById(userId);

        return taskService.updateTaskStatus(id, status, user);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTask(@PathVariable Long id, @RequestHeader("X-User-Id") Long userId) {
        User user = findUserById(userId);

        taskService.deleteTask(id, user);
    }

    private User findUserById(Long userId) {
        return userRepository.findById(userId).orElseThrow(() -> new UserNotFoundException("User not found"));
    }
}
