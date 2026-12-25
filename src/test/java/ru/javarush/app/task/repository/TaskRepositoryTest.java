
package ru.javarush.app.task.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import ru.javarush.app.task.entity.Task;
import ru.javarush.app.task.entity.enums.TaskPriority;
import ru.javarush.app.task.entity.enums.TaskStatus;
import ru.javarush.app.user.entity.User;
import ru.javarush.app.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class TaskRepositoryTest {

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private UserRepository userRepository;

    private User user;
    private Task task;

    @BeforeEach
    void initUser() {
        user = userRepository.saveAndFlush(new User("test@mail.ru", "passwordHash"));

        task = createTask("Test task", TaskStatus.TODO, TaskPriority.LOW, LocalDateTime.now().plusDays(2), user);
    }

    private Task createTask(String title, TaskStatus status, TaskPriority priority, LocalDateTime deadline, User user) {
        Task newTask = new Task();

        newTask.setTitle(title);
        newTask.setDescription("Test description");
        newTask.setStatus(status);
        newTask.setPriority(priority);
        newTask.setDeadline(deadline);
        newTask.setUser(user);

        return newTask;
    }

    @Test
    void saveTaskSuccess() {
        Task savedTask = taskRepository.saveAndFlush(task);

        assertNotNull(savedTask.getId());
        assertEquals(task.getTitle(), savedTask.getTitle());
        assertEquals(task.getDescription(), savedTask.getDescription());
        assertEquals(task.getStatus(), savedTask.getStatus());
        assertEquals(task.getPriority(), savedTask.getPriority());
        assertEquals(user.getId(), savedTask.getUser().getId());
    }

    @Test
    void findAllByUserSuccess() {
        taskRepository.saveAndFlush(task);

        Page<Task> result = taskRepository.findAllByUser(user, PageRequest.of(0, 10));

        assertEquals(1, result.getTotalElements());
        assertEquals("Test task", result.getContent().get(0).getTitle());
    }

    @Test
    void findAllByUserPaginationSuccess() {
        taskRepository.saveAndFlush(task);

        taskRepository.saveAndFlush(createTask("Second task", TaskStatus.IN_PROGRESS, TaskPriority.MEDIUM,
                LocalDateTime.now().plusDays(3), user));

        taskRepository.saveAndFlush(createTask("Third task", TaskStatus.COMPLETED, TaskPriority.HIGH,
                LocalDateTime.now().plusDays(4), user));

        Page<Task> result = taskRepository.findAllByUser(user, PageRequest.of(0, 2));

        assertEquals(3, result.getTotalElements());
        assertEquals(2, result.getContent().size());
        assertEquals(2, result.getTotalPages());
    }

    @Test
    void findByIdAndUserSuccess() {
        Task savedTask = taskRepository.saveAndFlush(task);

        Optional<Task> result = taskRepository.findByIdAndUser(savedTask.getId(), user);

        assertTrue(result.isPresent());
        assertEquals(savedTask.getId(), result.get().getId());
        assertEquals(user.getId(), result.get().getUser().getId());
    }

    @Test
    void findByIdAndUserNotFound() {
        Task savedTask = taskRepository.saveAndFlush(task);

        User anotherUser = userRepository.saveAndFlush(new User("another@mail.ru", "passwordHash"));

        Optional<Task> result = taskRepository.findByIdAndUser(savedTask.getId(), anotherUser);

        assertTrue(result.isEmpty());
    }

    @Test
    void findAllByUserAndStatusSuccess() {
        taskRepository.saveAndFlush(task);

        taskRepository.saveAndFlush(createTask("Completed task", TaskStatus.COMPLETED, TaskPriority.LOW,
                null, user));

        Page<Task> result = taskRepository.findAllByUserAndStatus(user, TaskStatus.TODO,
                PageRequest.of(0, 10));

        assertEquals(1, result.getTotalElements());
        assertEquals(TaskStatus.TODO, result.getContent().get(0).getStatus());
    }

    @Test
    void findAllByUserAndPrioritySuccess() {
        taskRepository.saveAndFlush(task);

        taskRepository.saveAndFlush(createTask("High priority task", TaskStatus.TODO, TaskPriority.HIGH,
                null, user));

        Page<Task> result = taskRepository.findAllByUserAndPriority(user, TaskPriority.HIGH,
                PageRequest.of(0, 10));

        assertEquals(1, result.getTotalElements());
        assertEquals(TaskPriority.HIGH, result.getContent().get(0).getPriority());
    }

    @Test
    void findAllByUserAndDeadlineBeforeSuccess() {
        LocalDateTime deadline = LocalDateTime.now();

        taskRepository.saveAndFlush(createTask("Expired task", TaskStatus.TODO, TaskPriority.LOW,
                deadline.minusDays(1), user));

        taskRepository.saveAndFlush(createTask("Future task", TaskStatus.TODO, TaskPriority.LOW,
                deadline.plusDays(2), user));

        Page<Task> result = taskRepository.findAllByUserAndDeadlineBefore(user, deadline,
                PageRequest.of(0, 10));

        assertEquals(1, result.getTotalElements());
        assertEquals("Expired task", result.getContent().get(0).getTitle());
    }

    @Test
    void countByUserAndStatusSuccess() {
        taskRepository.saveAndFlush(createTask("First completed task", TaskStatus.COMPLETED, TaskPriority.LOW,
                null, user));

        taskRepository.saveAndFlush(createTask("Second completed task", TaskStatus.COMPLETED, TaskPriority.HIGH,
                null, user));

        taskRepository.saveAndFlush(createTask("Task in progress", TaskStatus.IN_PROGRESS, TaskPriority.MEDIUM,
                null, user));

        long result = taskRepository.countByUserAndStatus(user, TaskStatus.COMPLETED);

        assertEquals(2L, result);
    }
}
