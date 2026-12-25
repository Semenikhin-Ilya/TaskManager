
package ru.javarush.app.task.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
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
@Validated
public class TaskController {

    private final TaskService taskService;
    private final UserRepository userRepository;

    public TaskController(TaskService taskService, UserRepository userRepository) {
        this.taskService = taskService;
        this.userRepository = userRepository;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponseDTO createTask(@AuthenticationPrincipal UserDetails principal,
                                      @RequestParam(required = false) Long ownerId,
                                      @Valid @RequestBody CreateTaskRequestDTO dto) {
        User requester = findCurrentUser(principal);

        return taskService.createTask(dto, requester, ownerId);
    }

    @GetMapping
    public Page<TaskResponseDTO> getTasks(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(required = false) Long ownerId,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) TaskPriority priority,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime deadlineBefore) {
        User requester = findCurrentUser(principal);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        return taskService.searchTasks(requester, ownerId, status, priority, deadlineBefore, pageable);
    }

    @GetMapping("/users/{userId}")
    public Page<TaskResponseDTO> getTasksForUser(
            @PathVariable Long userId,
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
    ) {
        User requester = findCurrentUser(principal);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        return taskService.getTasksForUser(userId, requester, pageable);
    }

    @GetMapping("/{id}")
    public TaskResponseDTO getTaskById(@PathVariable Long id, @AuthenticationPrincipal UserDetails principal) {
        User requester = findCurrentUser(principal);
        return taskService.getTaskById(id, requester);
    }

    @PutMapping("/{id}")
    public TaskResponseDTO updateTask(@PathVariable Long id, @AuthenticationPrincipal UserDetails principal,
                                      @Valid @RequestBody UpdateTaskRequestDTO dto) {
        User requester = findCurrentUser(principal);
        return taskService.updateTask(id, dto, requester);
    }

    @PatchMapping("/{id}/status")
    public TaskResponseDTO updateTaskStatus(@PathVariable Long id, @AuthenticationPrincipal UserDetails principal,
                                            @RequestParam TaskStatus status) {
        User requester = findCurrentUser(principal);
        return taskService.updateTaskStatus(id, status, requester);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTask(@PathVariable Long id, @AuthenticationPrincipal UserDetails principal) {
        User requester = findCurrentUser(principal);
        taskService.deleteTask(id, requester);
    }

    private User findCurrentUser(UserDetails principal) {
        return userRepository.findByEmail(principal.getUsername()).orElseThrow(() ->
                        new UserNotFoundException("User not found"));
    }
}
