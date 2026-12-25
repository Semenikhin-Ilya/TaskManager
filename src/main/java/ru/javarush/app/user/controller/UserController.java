package ru.javarush.app.user.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.javarush.app.user.dto.RegisterRequest;
import ru.javarush.app.user.dto.UpdatePasswordRequest;
import ru.javarush.app.user.service.UserService;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public ResponseEntity<Void> register(@Valid @RequestBody RegisterRequest request) {
        userService.registerUser(request.email(), request.password());

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PostMapping("/me/password")
    public ResponseEntity<Void> updatePassword(@AuthenticationPrincipal UserDetails currentUser,
                                               @Valid @RequestBody UpdatePasswordRequest request) {
        userService.updatePassword(currentUser.getUsername(), request.currentPassword(), request.newPassword());
        return ResponseEntity.noContent().build();
    }
}
