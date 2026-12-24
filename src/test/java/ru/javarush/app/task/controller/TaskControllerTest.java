
package ru.javarush.app.task.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import ru.javarush.app.exception.GlobalExceptionHandler;
import ru.javarush.app.task.dto.CreateTaskRequestDTO;
import ru.javarush.app.task.dto.TaskResponseDTO;
import ru.javarush.app.task.dto.UpdateTaskRequestDTO;
import ru.javarush.app.task.entity.enums.TaskPriority;
import ru.javarush.app.task.entity.enums.TaskStatus;
import ru.javarush.app.task.service.TaskService;
import ru.javarush.app.user.entity.User;
import ru.javarush.app.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TaskController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskService;

    @MockitoBean
    private UserRepository userRepository;

    private User user;
    private TaskResponseDTO responseDTO;

    @BeforeEach
    void initData() {
        user = new User("test@mail.ru", "passwordHash");

        responseDTO = new TaskResponseDTO(
                1L,
                "Learn Spring",
                "Learn Spring Boot",
                TaskStatus.TODO,
                TaskPriority.HIGH,
                LocalDateTime.of(2026, 12, 31, 23, 59),
                LocalDateTime.of(2026, 12, 20, 10, 0),
                LocalDateTime.of(2026, 12, 20, 10, 0)
        );

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
    }

    @Test
    void createTaskSuccess() throws Exception {
        String json = """
                {
                    "title": "Learn Spring",
                    "description": "Learn Spring Boot",
                    "priority": "HIGH",
                    "deadline": "2026-12-31T23:59:00"
                }
                """;

        when(taskService.createTask(any(CreateTaskRequestDTO.class), eq(user))).thenReturn(responseDTO);

        mockMvc.perform(post("/api/v1/tasks")
                        .header("X-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Learn Spring"))
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.priority").value("HIGH"));

        verify(taskService).createTask(any(CreateTaskRequestDTO.class), eq(user));
    }

    @Test
    void createTaskValidationError() throws Exception {
        String json = """
                {
                    "title": "",
                    "description": "Description",
                    "priority": "HIGH"
                }
                """;

        mockMvc.perform(post("/api/v1/tasks")
                        .header("X-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(taskService);
    }

    @Test
    void getAllTasksSuccess() throws Exception {
        when(taskService.getAllTasks(eq(user), any(Pageable.class))).thenReturn(Page.empty());

        mockMvc.perform(get("/api/v1/tasks")
                        .header("X-User-Id", 1L))
                .andExpect(status().isOk());

        Pageable expectedPageable = PageRequest.of(0, 10,
                Sort.by(Sort.Direction.DESC, "createdAt"));

        verify(taskService).getAllTasks(user, expectedPageable);
    }

    @Test
    void getTasksByStatusSuccess() throws Exception {
        when(taskService.getTasksByStatus(eq(user), eq(TaskStatus.IN_PROGRESS), any(Pageable.class))).thenReturn(Page.empty());

        mockMvc.perform(get("/api/v1/tasks")
                        .header("X-User-Id", 1L)
                        .param("status", "IN_PROGRESS")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk());

        verify(taskService).getTasksByStatus(eq(user), eq(TaskStatus.IN_PROGRESS), any(Pageable.class));
    }

    @Test
    void getTasksByPrioritySuccess() throws Exception {
        when(taskService.getTasksByPriority(eq(user), eq(TaskPriority.HIGH), any(Pageable.class))).thenReturn(Page.empty());

        mockMvc.perform(get("/api/v1/tasks")
                        .header("X-User-Id", 1L)
                        .param("priority", "HIGH"))
                .andExpect(status().isOk());

        verify(taskService).getTasksByPriority(eq(user), eq(TaskPriority.HIGH), any(Pageable.class));
    }

    @Test
    void getTasksBeforeDeadlineSuccess() throws Exception {
        LocalDateTime deadline = LocalDateTime.of(2026, 12, 31, 23, 59);

        when(taskService.getTasksBeforeDeadline(eq(user), eq(deadline), any(Pageable.class))).thenReturn(Page.empty());

        mockMvc.perform(get("/api/v1/tasks")
                        .header("X-User-Id", 1L)
                        .param("deadlineBefore", "2026-12-31T23:59:00"))
                .andExpect(status().isOk());

        verify(taskService).getTasksBeforeDeadline(eq(user), eq(deadline), any(Pageable.class));
    }

    @Test
    void getTaskByIdSuccess() throws Exception {
        when(taskService.getTaskById(1L, user)).thenReturn(responseDTO);

        mockMvc.perform(get("/api/v1/tasks/1")
                        .header("X-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Learn Spring"));

        verify(taskService).getTaskById(1L, user);
    }

    @Test
    void updateTaskSuccess() throws Exception {
        String json = """
                {
                    "title": "Updated title",
                    "description": "Updated description",
                    "priority": "MEDIUM",
                    "deadline": "2026-12-31T23:59:00"
                }
                """;

        when(taskService.updateTask(eq(1L), any(UpdateTaskRequestDTO.class), eq(user))).thenReturn(responseDTO);

        mockMvc.perform(put("/api/v1/tasks/1")
                        .header("X-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        verify(taskService).updateTask(eq(1L), any(UpdateTaskRequestDTO.class), eq(user));
    }

    @Test
    void updateTaskStatusSuccess() throws Exception {
        when(taskService.updateTaskStatus(1L, TaskStatus.COMPLETED, user)).thenReturn(responseDTO);

        mockMvc.perform(patch("/api/v1/tasks/1/status")
                        .header("X-User-Id", 1L)
                        .param("status", "COMPLETED"))
                .andExpect(status().isOk());

        verify(taskService).updateTaskStatus(1L, TaskStatus.COMPLETED, user);
    }

    @Test
    void deleteTaskSuccess() throws Exception {
        mockMvc.perform(delete("/api/v1/tasks/1")
                        .header("X-User-Id", 1L))
                .andExpect(status().isNoContent());

        verify(taskService).deleteTask(1L, user);
    }

    @Test
    void userNotFound() throws Exception {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/tasks")
                        .header("X-User-Id", 99L))
                .andExpect(status().isNotFound());

        verifyNoInteractions(taskService);
    }
}
