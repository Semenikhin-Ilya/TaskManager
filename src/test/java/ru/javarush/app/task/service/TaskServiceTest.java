
package ru.javarush.app.task.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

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
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private TaskMapper taskMapper;

    @Mock
    private UserRepository userRepository;

    private TaskService taskService;

    @Mock
    private MeterRegistry meterRegistry;

    @Mock
    private Counter tasksCreatedCounter;

    @Mock
    private Counter tasksCompletedCounter;

    private User user;
    private User admin;
    private Task task;
    private TaskResponseDTO responseDTO;
    private PageRequest pageable;

    @BeforeEach
    void initData() {
        user = new User("test@mail.ru", "passwordHash");
        admin = new User("admin@mail.ru", "passwordHash");

        ReflectionTestUtils.setField(user, "id", 1L);
        ReflectionTestUtils.setField(admin, "id", 2L);

        admin.setRole(UserRole.ADMIN);

        task = new Task();
        task.setTitle("Test task");
        task.setDescription("Test description");
        task.setStatus(TaskStatus.TODO);
        task.setPriority(TaskPriority.LOW);
        task.setUser(user);
        task.setDeadline(LocalDateTime.now().plusDays(2));

        responseDTO = new TaskResponseDTO(
                1L,
                "Test task",
                "Test description",
                TaskStatus.TODO,
                TaskPriority.LOW,
                task.getDeadline(),
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        pageable = PageRequest.of(0, 10);

        when(meterRegistry.counter("tasks.created"))
                .thenReturn(tasksCreatedCounter);

        when(meterRegistry.counter("tasks.completed"))
                .thenReturn(tasksCompletedCounter);

        taskService = new TaskService(
                taskRepository,
                taskMapper,
                userRepository,
                meterRegistry
        );
    }

    @Test
    void createTaskSuccessAssignsRequesterAsOwner() {
        CreateTaskRequestDTO dto = new CreateTaskRequestDTO(
                "Test task",
                "Test description",
                TaskPriority.LOW,
                task.getDeadline()
        );

        when(taskMapper.toEntity(dto, user)).thenReturn(task);
        when(taskRepository.save(task)).thenReturn(task);
        when(taskMapper.toResponseDTO(task)).thenReturn(responseDTO);

        TaskResponseDTO result = taskService.createTask(dto, user);

        assertEquals(responseDTO, result);
        verify(taskMapper).toEntity(dto, user);
        verify(taskRepository).save(task);
        verify(tasksCreatedCounter).increment();
    }

    @Test
    void adminCanCreateTaskForAnotherUser() {
        CreateTaskRequestDTO dto = new CreateTaskRequestDTO(
                "Test task",
                "Test description",
                TaskPriority.LOW,
                task.getDeadline()
        );

        when(userRepository.findById(7L)).thenReturn(Optional.of(user));
        when(taskMapper.toEntity(dto, user)).thenReturn(task);
        when(taskRepository.save(task)).thenReturn(task);
        when(taskMapper.toResponseDTO(task)).thenReturn(responseDTO);

        taskService.createTask(dto, admin, 7L);

        verify(userRepository).findById(7L);
        verify(taskMapper).toEntity(dto, user);
        verify(tasksCreatedCounter).increment();
    }

    @Test
    void regularUserCannotCreateTaskForAnotherUser() {
        CreateTaskRequestDTO dto = new CreateTaskRequestDTO(
                "Test task",
                "Test description",
                TaskPriority.LOW,
                task.getDeadline()
        );

        assertThrows(
                TaskAccessDeniedException.class,
                () -> taskService.createTask(dto, user, 7L)
        );

        verifyNoInteractions(userRepository, taskMapper, taskRepository);
        verify(tasksCreatedCounter, never()).increment();
    }

    @Test
    void searchTasksForUserUsesCombinedSpecification() {
        Page<Task> taskPage = new PageImpl<>(List.of(task));

        when(taskRepository.findAll(
                any(Specification.class),
                eq(pageable)
        )).thenReturn(taskPage);

        when(taskMapper.toResponseDTO(task)).thenReturn(responseDTO);

        Page<TaskResponseDTO> result = taskService.searchTasks(
                user,
                null,
                TaskStatus.TODO,
                TaskPriority.LOW,
                task.getDeadline(),
                pageable
        );

        assertEquals(1, result.getTotalElements());

        verify(taskRepository).findAll(
                any(Specification.class),
                eq(pageable)
        );
    }

    @Test
    void adminCanSearchAllTasks() {
        when(taskRepository.findAll(
                any(Specification.class),
                eq(pageable)
        )).thenReturn(Page.empty());

        Page<TaskResponseDTO> result = taskService.searchTasks(
                admin,
                null,
                null,
                null,
                null,
                pageable
        );

        assertTrue(result.isEmpty());

        verify(taskRepository).findAll(
                any(Specification.class),
                eq(pageable)
        );
    }

    @Test
    void userCannotFilterTasksByAnotherOwner() {
        assertThrows(
                TaskAccessDeniedException.class,
                () -> taskService.searchTasks(
                        user,
                        7L,
                        null,
                        null,
                        null,
                        pageable
                )
        );

        verifyNoInteractions(taskRepository);
    }

    @Test
    void adminCanGetTasksForSelectedUser() {
        when(userRepository.existsById(7L)).thenReturn(true);
        when(taskRepository.findAllByUserId(7L, pageable))
                .thenReturn(Page.empty());

        Page<TaskResponseDTO> result =
                taskService.getTasksForUser(7L, admin, pageable);

        assertTrue(result.isEmpty());

        verify(taskRepository).findAllByUserId(7L, pageable);
    }

    @Test
    void regularUserCannotGetTasksForSelectedUser() {
        assertThrows(
                TaskAccessDeniedException.class,
                () -> taskService.getTasksForUser(7L, user, pageable)
        );

        verifyNoInteractions(userRepository, taskRepository);
    }

    @Test
    void getTaskByIdSuccess() {
        when(taskRepository.findByIdAndUser(1L, user))
                .thenReturn(Optional.of(task));

        when(taskMapper.toResponseDTO(task))
                .thenReturn(responseDTO);

        TaskResponseDTO result = taskService.getTaskById(1L, user);

        assertEquals(1L, result.id());

        verify(taskRepository).findByIdAndUser(1L, user);
    }

    @Test
    void userCannotReadAnotherUsersTask() {
        when(taskRepository.findByIdAndUser(1L, user))
                .thenReturn(Optional.empty());

        assertThrows(
                TaskNotFoundException.class,
                () -> taskService.getTaskById(1L, user)
        );

        verify(taskRepository).findByIdAndUser(1L, user);
        verifyNoInteractions(taskMapper);
    }

    @Test
    void adminCanReadAnotherUsersTask() {
        when(taskRepository.findById(1L))
                .thenReturn(Optional.of(task));

        when(taskMapper.toResponseDTO(task))
                .thenReturn(responseDTO);

        assertEquals(
                responseDTO,
                taskService.getTaskById(1L, admin)
        );

        verify(taskRepository).findById(1L);
    }

    @Test
    void updateTaskSuccess() {
        UpdateTaskRequestDTO dto = new UpdateTaskRequestDTO(
                "Updated title",
                "Updated description",
                TaskPriority.HIGH,
                task.getDeadline()
        );

        when(taskRepository.findByIdAndUser(1L, user))
                .thenReturn(Optional.of(task));

        when(taskRepository.save(task)).thenReturn(task);
        when(taskMapper.toResponseDTO(task)).thenReturn(responseDTO);

        TaskResponseDTO result = taskService.updateTask(1L, dto, user);

        assertNotNull(result);

        verify(taskMapper).updateEntity(task, dto);
        verify(taskRepository).save(task);
    }

    @Test
    void completedTaskCannotBeEdited() {
        task.setStatus(TaskStatus.COMPLETED);

        UpdateTaskRequestDTO dto = new UpdateTaskRequestDTO(
                "Updated",
                "Description",
                TaskPriority.HIGH,
                null
        );

        when(taskRepository.findByIdAndUser(1L, user))
                .thenReturn(Optional.of(task));

        assertThrows(
                TaskEditingNotAllowedException.class,
                () -> taskService.updateTask(1L, dto, user)
        );

        verify(taskRepository, never()).save(any());
        verify(taskMapper, never()).updateEntity(any(), any());
    }

    @Test
    void userCannotEditAnotherUsersTask() {
        UpdateTaskRequestDTO dto = new UpdateTaskRequestDTO(
                "Updated title",
                "Updated description",
                TaskPriority.HIGH,
                task.getDeadline()
        );

        when(taskRepository.findByIdAndUser(1L, user))
                .thenReturn(Optional.empty());

        assertThrows(
                TaskNotFoundException.class,
                () -> taskService.updateTask(1L, dto, user)
        );

        verify(taskRepository, never()).save(any());
        verify(taskMapper, never()).updateEntity(any(), any());
    }

    @Test
    void updateTaskStatusAllowsTodoToInProgress() {
        when(taskRepository.findByIdAndUser(1L, user))
                .thenReturn(Optional.of(task));

        when(taskRepository.save(task)).thenReturn(task);
        when(taskMapper.toResponseDTO(task)).thenReturn(responseDTO);

        taskService.updateTaskStatus(1L, TaskStatus.IN_PROGRESS, user);

        assertEquals(TaskStatus.IN_PROGRESS, task.getStatus());

        verify(taskRepository).save(task);
        verify(tasksCompletedCounter, never()).increment();
    }

    @Test
    void updateTaskStatusAllowsInProgressToCompleted() {
        task.setStatus(TaskStatus.IN_PROGRESS);

        when(taskRepository.findByIdAndUser(1L, user))
                .thenReturn(Optional.of(task));

        when(taskRepository.save(task)).thenReturn(task);
        when(taskMapper.toResponseDTO(task)).thenReturn(responseDTO);

        taskService.updateTaskStatus(1L, TaskStatus.COMPLETED, user);

        assertEquals(TaskStatus.COMPLETED, task.getStatus());

        verify(taskRepository).save(task);
        verify(tasksCompletedCounter).increment();
    }

    @Test
    void updateTaskStatusRejectsTodoToCompleted() {
        when(taskRepository.findByIdAndUser(1L, user))
                .thenReturn(Optional.of(task));

        assertThrows(
                TaskStatusTransitionException.class,
                () -> taskService.updateTaskStatus(
                        1L,
                        TaskStatus.COMPLETED,
                        user
                )
        );

        verify(taskRepository, never()).save(any());
        verify(tasksCompletedCounter, never()).increment();
    }

    @Test
    void completedTaskCannotChangeStatus() {
        task.setStatus(TaskStatus.COMPLETED);

        when(taskRepository.findByIdAndUser(1L, user))
                .thenReturn(Optional.of(task));

        assertThrows(
                TaskStatusTransitionException.class,
                () -> taskService.updateTaskStatus(
                        1L,
                        TaskStatus.TODO,
                        user
                )
        );

        verify(taskRepository, never()).save(any());
        verify(tasksCompletedCounter, never()).increment();
    }

    @Test
    void deleteTaskSuccess() {
        when(taskRepository.findByIdAndUser(1L, user))
                .thenReturn(Optional.of(task));

        taskService.deleteTask(1L, user);

        verify(taskRepository).delete(task);
    }

    @Test
    void userCannotDeleteAnotherUsersTask() {
        when(taskRepository.findByIdAndUser(1L, user))
                .thenReturn(Optional.empty());

        assertThrows(
                TaskNotFoundException.class,
                () -> taskService.deleteTask(1L, user)
        );

        verify(taskRepository, never()).delete(any(Task.class));
    }

    @Test
    void adminCanDeleteAnotherUsersTask() {
        when(taskRepository.findById(1L))
                .thenReturn(Optional.of(task));

        taskService.deleteTask(1L, admin);

        verify(taskRepository).delete(task);
    }

    @Test
    void completedTaskCanBeDeleted() {
        task.setStatus(TaskStatus.COMPLETED);

        when(taskRepository.findByIdAndUser(1L, user))
                .thenReturn(Optional.of(task));

        taskService.deleteTask(1L, user);

        verify(taskRepository).delete(task);
    }

    @Test
    void cancelledTaskCanBeDeleted() {
        task.setStatus(TaskStatus.CANCELLED);

        when(taskRepository.findByIdAndUser(1L, user))
                .thenReturn(Optional.of(task));

        taskService.deleteTask(1L, user);

        verify(taskRepository).delete(task);
    }

    @Test
    void getCompletedTasksCountSuccess() {
        when(taskRepository.countByUserAndStatus(
                user,
                TaskStatus.COMPLETED
        )).thenReturn(5L);

        assertEquals(5L, taskService.getCompletedTasksCount(user));

        verify(taskRepository).countByUserAndStatus(
                user,
                TaskStatus.COMPLETED
        );
    }

    @Test
    void adminCannotGetTasksForUnknownUser() {
        when(userRepository.existsById(404L)).thenReturn(false);

        assertThrows(
                UserNotFoundException.class,
                () -> taskService.getTasksForUser(404L, admin, pageable)
        );

        verify(taskRepository, never())
                .findAllByUserId(anyLong(), any());
    }
}
