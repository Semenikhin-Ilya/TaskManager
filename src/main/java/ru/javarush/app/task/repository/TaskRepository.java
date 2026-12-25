
package ru.javarush.app.task.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import ru.javarush.app.task.entity.Task;
import ru.javarush.app.task.entity.enums.TaskPriority;
import ru.javarush.app.task.entity.enums.TaskStatus;
import ru.javarush.app.user.entity.User;

import java.time.LocalDateTime;
import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {

    Page<Task> findAllByUser(User user, Pageable pageable);

    Optional<Task> findByIdAndUser(Long id, User user);

    Page<Task> findAllByUserId(Long userId, Pageable pageable);

    Page<Task> findAllByUserAndStatus(User user, TaskStatus status, Pageable pageable);

    Page<Task> findAllByUserAndPriority(User user, TaskPriority priority, Pageable pageable);

    Page<Task> findAllByUserAndDeadlineBefore(User user, LocalDateTime deadline, Pageable pageable);

    long countByUserAndStatus(User user, TaskStatus status);
}
