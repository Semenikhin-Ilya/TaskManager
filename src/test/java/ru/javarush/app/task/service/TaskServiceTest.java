
package ru.javarush.app.task.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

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
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private TaskMapper taskMapper;

    @InjectMocks
    private TaskService taskService;

    private User user;
    private Task task;
    private TaskResponseDTO responseDTO;

    @BeforeEach
    void initData() {
        user = new User("test@mail.ru", "passwordHash");

        task = new Task();
        task.setTitle("Test task");
        task.setDescription("Test description");
        task.setStatus(TaskStatus.TODO);
        task.setPriority(TaskPriority.LOW);
        task.setDeadline(LocalDateTime.now().plusDays(2));

        responseDTO = new TaskResponseDTO(1L, "Test task", "Test description", TaskStatus.TODO,
                TaskPriority.LOW, task.getDeadline(), LocalDateTime.now(), LocalDateTime.now());
    }

    @Test
    void createTaskSuccess() {
        CreateTaskRequestDTO dto = new CreateTaskRequestDTO("Test task", "Test description",
                TaskPriority.LOW, task.getDeadline());

        when(taskMapper.toEntity(dto, user)).thenReturn(task);
        when(taskRepository.save(task)).thenReturn(task);
        when(taskMapper.toResponseDTO(task)).thenReturn(responseDTO);

        TaskResponseDTO result = taskService.createTask(dto, user);

        assertNotNull(result);
        assertEquals(responseDTO.title(), result.title());
        assertEquals(responseDTO.status(), result.status());

        verify(taskMapper).toEntity(dto, user);
        verify(taskRepository).save(task);
        verify(taskMapper).toResponseDTO(task);
    }

    @Test
    void getAllTasksSuccess() {
        PageRequest pageable = PageRequest.of(0, 10);
        Page<Task> taskPage = new PageImpl<>(List.of(task));

        when(taskRepository.findAllByUser(user, pageable)).thenReturn(taskPage);
        when(taskMapper.toResponseDTO(task)).thenReturn(responseDTO);

        Page<TaskResponseDTO> result = taskService.getAllTasks(user, pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals("Test task", result.getContent().get(0).title());

        verify(taskRepository).findAllByUser(user, pageable);
        verify(taskMapper).toResponseDTO(task);
    }

    @Test
    void getTaskByIdSuccess() {
        when(taskRepository.findByIdAndUser(1L, user)).thenReturn(Optional.of(task));
        when(taskMapper.toResponseDTO(task)).thenReturn(responseDTO);

        TaskResponseDTO result = taskService.getTaskById(1L, user);

        assertNotNull(result);
        assertEquals(1L, result.id());

        verify(taskRepository).findByIdAndUser(1L, user);
        verify(taskMapper).toResponseDTO(task);
    }

    @Test
    void getTaskByIdNotFound() {
        when(taskRepository.findByIdAndUser(1L, user)).thenReturn(Optional.empty());

        assertThrows(TaskNotFoundException.class, () -> taskService.getTaskById(1L, user));

        verify(taskRepository).findByIdAndUser(1L, user);
        verifyNoInteractions(taskMapper);
    }

    @Test
    void getTasksByStatusSuccess() {
        PageRequest pageable = PageRequest.of(0, 10);
        Page<Task> taskPage = new PageImpl<>(List.of(task));

        when(taskRepository.findAllByUserAndStatus(user, TaskStatus.TODO, pageable)).thenReturn(taskPage);

        when(taskMapper.toResponseDTO(task)).thenReturn(responseDTO);

        Page<TaskResponseDTO> result = taskService.getTasksByStatus(user, TaskStatus.TODO, pageable);

        assertEquals(1, result.getTotalElements());

        verify(taskRepository).findAllByUserAndStatus(user, TaskStatus.TODO, pageable);
    }

    @Test
    void getTasksByPrioritySuccess() {
        PageRequest pageable = PageRequest.of(0, 10);
        Page<Task> taskPage = new PageImpl<>(List.of(task));

        when(taskRepository.findAllByUserAndPriority(user, TaskPriority.LOW, pageable)).thenReturn(taskPage);

        when(taskMapper.toResponseDTO(task)).thenReturn(responseDTO);

        Page<TaskResponseDTO> result = taskService.getTasksByPriority(user, TaskPriority.LOW, pageable);

        assertEquals(1, result.getTotalElements());

        verify(taskRepository).findAllByUserAndPriority(user, TaskPriority.LOW, pageable);
    }

    @Test
    void getTasksBeforeDeadlineSuccess() {
        PageRequest pageable = PageRequest.of(0, 10);
        LocalDateTime deadline = LocalDateTime.now().plusDays(5);
        Page<Task> taskPage = new PageImpl<>(List.of(task));

        when(taskRepository.findAllByUserAndDeadlineBefore(user, deadline, pageable)).thenReturn(taskPage);

        when(taskMapper.toResponseDTO(task)).thenReturn(responseDTO);

        Page<TaskResponseDTO> result = taskService.getTasksBeforeDeadline(user, deadline, pageable);

        assertEquals(1, result.getTotalElements());

        verify(taskRepository).findAllByUserAndDeadlineBefore(user, deadline, pageable);
    }

    @Test
    void updateTaskSuccess() {
        UpdateTaskRequestDTO dto = new UpdateTaskRequestDTO("Updated title", "Updated description",
                TaskPriority.HIGH, task.getDeadline());

        when(taskRepository.findByIdAndUser(1L, user)).thenReturn(Optional.of(task));

        doNothing().when(taskMapper).updateEntity(task, dto);
        when(taskMapper.toResponseDTO(task)).thenReturn(responseDTO);

        TaskResponseDTO result = taskService.updateTask(1L, dto, user);

        assertNotNull(result);

        verify(taskMapper).updateEntity(task, dto);
        verify(taskRepository).save(task);
    }

    @Test
    void updateCompletedTaskNotAllowed() {
        task.setStatus(TaskStatus.COMPLETED);

        UpdateTaskRequestDTO dto = new UpdateTaskRequestDTO("Updated title", "Updated description",
                TaskPriority.HIGH, task.getDeadline());

        when(taskRepository.findByIdAndUser(1L, user)).thenReturn(Optional.of(task));

        assertThrows(TaskEditingNotAllowedException.class, () -> taskService.updateTask(1L, dto, user));

        verify(taskMapper, never()).updateEntity(any(), any());
        verify(taskRepository, never()).save(any());
    }

    @Test
    void updateCancelledTaskNotAllowed() {
        task.setStatus(TaskStatus.CANCELLED);

        UpdateTaskRequestDTO dto = new UpdateTaskRequestDTO("Updated title", "Updated description",
                TaskPriority.HIGH, task.getDeadline());

        when(taskRepository.findByIdAndUser(1L, user)).thenReturn(Optional.of(task));

        assertThrows(TaskEditingNotAllowedException.class, () -> taskService.updateTask(1L, dto, user));

        verify(taskMapper, never()).updateEntity(any(), any());
        verify(taskRepository, never()).save(any());
    }

    @Test
    void updateTaskStatusSuccess() {
        when(taskRepository.findByIdAndUser(1L, user)).thenReturn(Optional.of(task));

        when(taskMapper.toResponseDTO(task)).thenReturn(responseDTO);

        TaskResponseDTO result = taskService.updateTaskStatus(1L, TaskStatus.IN_PROGRESS, user);

        assertNotNull(result);
        assertEquals(TaskStatus.IN_PROGRESS, task.getStatus());

        verify(taskRepository).save(task);
    }

    @Test
    void updateTaskStatusInvalid() {
        when(taskRepository.findByIdAndUser(1L, user)).thenReturn(Optional.of(task));

        assertThrows(TaskStatusTransitionException.class, () -> taskService.updateTaskStatus(1L,
                TaskStatus.COMPLETED, user));

        verify(taskRepository, never()).save(any());
    }

    @Test
    void completedTaskCannotChangeStatus() {
        task.setStatus(TaskStatus.COMPLETED);

        when(taskRepository.findByIdAndUser(1L, user)).thenReturn(Optional.of(task));

        assertThrows(TaskStatusTransitionException.class, () -> taskService.updateTaskStatus(1L,
                TaskStatus.TODO, user));

        verify(taskRepository, never()).save(any());
    }

    @Test
    void deleteTaskSuccess() {
        when(taskRepository.findByIdAndUser(1L, user)).thenReturn(Optional.of(task));

        taskService.deleteTask(1L, user);

        verify(taskRepository).delete(task);
    }

    @Test
    void getCompletedTasksCountSuccess() {
        when(taskRepository.countByUserAndStatus(user, TaskStatus.COMPLETED)).thenReturn(5L);

        long result = taskService.getCompletedTasksCount(user);

        assertEquals(5L, result);

        verify(taskRepository).countByUserAndStatus(user, TaskStatus.COMPLETED);
    }
}
