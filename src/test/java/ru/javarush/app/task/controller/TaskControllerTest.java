package ru.javarush.app.task.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.javarush.app.exception.GlobalExceptionHandler;
import ru.javarush.app.security.jwt.JwtAuthenticationFilter;
import ru.javarush.app.task.dto.CreateTaskRequestDTO;
import ru.javarush.app.task.dto.TaskResponseDTO;
import ru.javarush.app.task.dto.UpdateTaskRequestDTO;
import ru.javarush.app.task.entity.enums.TaskPriority;
import ru.javarush.app.task.entity.enums.TaskStatus;
import ru.javarush.app.task.service.TaskService;
import ru.javarush.app.testconfig.TestSecurityConfig;
import ru.javarush.app.user.entity.User;
import ru.javarush.app.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = TaskController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = ru.javarush.app.security.jwt.JwtAuthenticationFilter.class
        ))
@Import({GlobalExceptionHandler.class, TestSecurityConfig.class})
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
        responseDTO = new TaskResponseDTO(1L, "Learn Spring", "Learn Spring Boot", TaskStatus.TODO,
                TaskPriority.HIGH, LocalDateTime.of(2026, 12, 31, 23, 59),
                LocalDateTime.of(2026, 12, 20, 10, 0), LocalDateTime.of(2026, 12, 20, 10, 0));
        when(userRepository.findByEmail("test@mail.ru")).thenReturn(Optional.of(user));
    }

    @Test
    void createTaskSuccess() throws Exception {
        String json = """
                {
                    "title":"Learn Spring",
                    "description":"Learn Spring Boot",
                     "priority":"HIGH",
                     "deadline":"2026-12-31T23:59:00"
                }
                """;
        when(taskService.createTask(any(CreateTaskRequestDTO.class), eq(user), isNull())).thenReturn(responseDTO);

        mockMvc.perform(post("/api/v1/tasks")
                        .with(user("test@mail.ru"))
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Learn Spring"));

        verify(taskService).createTask(any(CreateTaskRequestDTO.class), eq(user), isNull());
    }

    @Test
    void createTaskValidationError() throws Exception {
        String json = """
             {
                "title":"",
                "description":"Description",
                "priority":"HIGH"
             }
             """;

        mockMvc.perform(post("/api/v1/tasks").with(user("test@mail.ru"))
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(taskService);
    }

    @Test
    void getTasksWithCombinedFilters() throws Exception {
        LocalDateTime deadline = LocalDateTime.of(2026, 12, 31, 23, 59);
        when(taskService.searchTasks(eq(user), isNull(), eq(TaskStatus.IN_PROGRESS), eq(TaskPriority.HIGH),
                eq(deadline), any(Pageable.class))).thenReturn(Page.empty());

        mockMvc.perform(get("/api/v1/tasks").with(user("test@mail.ru"))
                        .param("status", "IN_PROGRESS").param("priority", "HIGH")
                        .param("deadlineBefore", "2026-12-31T23:59:00"))
                .andExpect(status().isOk());

        verify(taskService).searchTasks(eq(user), isNull(), eq(TaskStatus.IN_PROGRESS), eq(TaskPriority.HIGH),
                eq(deadline), eq(PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt"))));
    }

    @Test
    void getTasksPassesPagination() throws Exception {
        when(taskService.searchTasks(eq(user), isNull(), isNull(), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(Page.empty());

        mockMvc.perform(get("/api/v1/tasks").with(user("test@mail.ru"))
                        .param("page", "2").param("size", "25"))
                .andExpect(status().isOk());

        verify(taskService).searchTasks(eq(user), isNull(), isNull(), isNull(), isNull(),
                eq(PageRequest.of(2, 25, Sort.by(Sort.Direction.DESC, "createdAt"))));
    }

    @Test
    void getTaskByIdSuccess() throws Exception {
        when(taskService.getTaskById(1L, user)).thenReturn(responseDTO);

        mockMvc.perform(get("/api/v1/tasks/1").with(user("test@mail.ru")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1));

        verify(taskService).getTaskById(1L, user);
    }

    @Test
    void updateTaskSuccess() throws Exception {
        String json = """
                {
                    "title":"Updated title",
                    "description":"Updated description",
                    "priority":"MEDIUM",
                    "deadline":"2026-12-31T23:59:00"
                }
                """;
        when(taskService.updateTask(eq(1L), any(UpdateTaskRequestDTO.class), eq(user))).thenReturn(responseDTO);

        mockMvc.perform(put("/api/v1/tasks/1").with(user("test@mail.ru"))
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk());

        verify(taskService).updateTask(eq(1L), any(UpdateTaskRequestDTO.class), eq(user));
    }

    @Test
    void updateTaskStatusSuccess() throws Exception {
        when(taskService.updateTaskStatus(1L, TaskStatus.COMPLETED, user)).thenReturn(responseDTO);

        mockMvc.perform(patch("/api/v1/tasks/1/status").with(user("test@mail.ru"))
                        .param("status", "COMPLETED"))
                .andExpect(status().isOk());

        verify(taskService).updateTaskStatus(1L, TaskStatus.COMPLETED, user);
    }

    @Test
    void deleteTaskSuccess() throws Exception {
        mockMvc.perform(delete("/api/v1/tasks/1").with(user("test@mail.ru")))
                .andExpect(status().isNoContent());

        verify(taskService).deleteTask(1L, user);
    }

    @Test
    void getTasksForUserDelegatesToService() throws Exception {
        when(taskService.getTasksForUser(eq(42L), eq(user), any(Pageable.class))).thenReturn(Page.empty());

        mockMvc.perform(get("/api/v1/tasks/users/42").with(user("test@mail.ru")))
                .andExpect(status().isOk());

        verify(taskService).getTasksForUser(eq(42L), eq(user),
                eq(PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt"))));
    }
}
