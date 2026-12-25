package ru.javarush.app.user.service;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import ru.javarush.app.security.refresh.RefreshTokenService;
import ru.javarush.app.user.entity.User;
import ru.javarush.app.user.exception.EmailAlreadyExistsException;
import ru.javarush.app.user.exception.InvalidCurrentPasswordException;
import ru.javarush.app.user.exception.UserNotFoundException;
import ru.javarush.app.user.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, RefreshTokenService refreshTokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenService = refreshTokenService;
    }

    public void registerUser(String email, String password) {
        email = email.strip().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException("The email already exists");
        }

        User user = new User(email, passwordEncoder.encode(password));
        userRepository.save(user);
    }

    @Transactional
    public void updatePassword(String email, String currentPassword, String newPassword) {
        email = email.strip().toLowerCase();

        User user = userRepository.findByEmail(email).orElseThrow(() -> new UserNotFoundException("Email not found"));

        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new InvalidCurrentPasswordException("Wrong password");
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        refreshTokenService.revokeAllUserTokens(user.getId());
    }
}
