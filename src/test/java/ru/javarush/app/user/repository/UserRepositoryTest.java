package ru.javarush.app.user.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import ru.javarush.app.user.entity.User;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    private User user;

    @BeforeEach
    void initUser() {
        user = new User("newuser@mail.ru", "password");
    }
    @Test
    void saveUserSuccess() {
        User savedUser = userRepository.save(user);

        assertNotNull(savedUser.getId());

        assertEquals(user.getEmail(), savedUser.getEmail());
        assertEquals(user.getPasswordHash(), savedUser.getPasswordHash());
    }

    @Test
    void findByEmailSuccess() {
        userRepository.save(user);

        Optional<User> optionalUser = userRepository.findByEmail(user.getEmail());

        assertTrue(optionalUser.isPresent());

        User findUser = optionalUser.get();

        assertNotNull(findUser.getId());

        assertEquals(user.getEmail(), findUser.getEmail());
        assertEquals(user.getPasswordHash(), findUser.getPasswordHash());
    }

    @Test
    void existsByEmailSuccess() {
        userRepository.save(user);
        assertTrue(userRepository.existsByEmail(user.getEmail()));
    }

    @Test
    void findByEmailNotFound() {
        assertTrue(userRepository.findByEmail(user.getEmail()).isEmpty());
    }

    @Test
    void existsByEmailFalse() {
        assertFalse(userRepository.existsByEmail(user.getEmail()));
    }

    @Test
    void saveUserWithDuplicateEmail() {
        User duplicateUser = new User(user.getEmail(), user.getPasswordHash());

        userRepository.saveAndFlush(user);
        assertThrows(DataIntegrityViolationException.class, () -> userRepository.saveAndFlush(duplicateUser));
    }
}