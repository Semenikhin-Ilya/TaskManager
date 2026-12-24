package ru.javarush.app.user.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import ru.javarush.app.user.entity.User;
import ru.javarush.app.user.exception.EmailAlreadyExistsException;
import ru.javarush.app.user.exception.InvalidCurrentPasswordException;
import ru.javarush.app.user.exception.UserNotFoundException;
import ru.javarush.app.user.repository.UserRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private String email;
    private String password;
    private String encodedPassword;


    @BeforeEach
    void initArguments() {
        email = "newuser@email.ru";
        password = "password";
        encodedPassword = "encodedPassword";
    }

    @Test
    void registerUserSuccess() {
        when(userRepository.existsByEmail(email)).thenReturn(false);
        when(passwordEncoder.encode(password)).thenReturn(encodedPassword);

        userService.registerUser(email, password);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);

        verify(passwordEncoder).encode(password);
        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();

        assertEquals(savedUser.getEmail(), email);
        assertEquals(savedUser.getPasswordHash(), encodedPassword);
    }

    @Test
    void registerUserWithExistingEmail() {
        when(userRepository.existsByEmail(email)).thenReturn(true);

        EmailAlreadyExistsException exception = assertThrows(EmailAlreadyExistsException.class, () -> userService.registerUser(email, password));

        assertEquals("The email already exists", exception.getMessage());

        verify(passwordEncoder, never()).encode(anyString());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void updatePasswordSuccess() {
        String newPassword = "newPassword";
        String newEncodedPassword = "newEncodedPassword";

        when(userRepository.findByEmail(email)).thenReturn(Optional.of(new User(email, encodedPassword)));
        when(passwordEncoder.matches(password, encodedPassword)).thenReturn(true);
        when(passwordEncoder.encode(newPassword)).thenReturn(newEncodedPassword);

        userService.updatePassword(email, password, newPassword);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();

        assertEquals(savedUser.getEmail(), email);
        assertEquals(savedUser.getPasswordHash(), newEncodedPassword);
    }

    @Test
    void updatePasswordWithWrongCurrentPassword() {
        password = "wrongPassword";
        String newPassword = "newPassword";

        when(userRepository.findByEmail(email)).thenReturn(Optional.of(new User(email, encodedPassword)));
        when(passwordEncoder.matches(password, encodedPassword)).thenReturn(false);

        InvalidCurrentPasswordException exception = assertThrows(InvalidCurrentPasswordException.class, () -> userService.updatePassword(email, password, newPassword));

        assertEquals("Wrong password", exception.getMessage());

        verify(passwordEncoder, never()).encode(anyString());
        verify(userRepository, never()).save(any(User.class));

    }

    @Test
    void updatePasswordWhenUserNotFound() {
        String newPassword = "newPassword";

        when(userRepository.findByEmail(email)).thenReturn(Optional.empty());

        UserNotFoundException exception = assertThrows(UserNotFoundException.class, () -> userService.updatePassword(email, password, newPassword));

        assertEquals("Email not found", exception.getMessage());

        verify(passwordEncoder, never()).encode(anyString());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void registerUserNormalizesEmail() {
        String rawEmail = "       NewUser@email.ru       ";
        String emailNormalize = "newuser@email.ru";

        when(userRepository.existsByEmail(emailNormalize)).thenReturn(false);

        userService.registerUser(rawEmail, password);

        verify(userRepository).existsByEmail(emailNormalize);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();

        assertEquals(emailNormalize, savedUser.getEmail());
    }
}