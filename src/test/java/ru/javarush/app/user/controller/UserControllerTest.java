package ru.javarush.app.user.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.javarush.app.user.exception.EmailAlreadyExistsException;
import ru.javarush.app.user.exception.InvalidCurrentPasswordException;
import ru.javarush.app.user.exception.UserNotFoundException;
import ru.javarush.app.user.service.UserService;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Test
    void registerUserSuccess() throws Exception {
        String email = "newuser@email.ru";
        String password = "password";

        String json = """
                {
                    "email": "newuser@email.ru",
                    "password": "password"
                }
                """;

        mockMvc.perform(post("/api/v1/users/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isCreated());

        verify(userService).registerUser(email, password);
    }

    @Test
    void updatePasswordSuccess() throws Exception {
        String email = "newuser@email.ru";
        String password = "password";
        String newPassword = "newPassword";

        String json = """
                {
                    "email": "newuser@email.ru",
                    "currentPassword": "password",
                    "newPassword": "newPassword"
                }
                """;

        mockMvc.perform(post("/api/v1/users/update/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isNoContent());

        verify(userService).updatePassword(email, password, newPassword);
    }

    @Test
    void registerUserWithInvalidEmail() throws Exception {
        String json = """
                {
                    "email": "newuseremail.ru",
                    "password": "password"
                }
                """;

        mockMvc.perform(post("/api/v1/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void registerUserWithEmptyEmail() throws Exception {
        String json = """
                {
                    "email": "",
                    "password": "password"
                }
                """;

        mockMvc.perform(post("/api/v1/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void registerUserWithInvalidPassword() throws Exception {
        String json = """
                {
                    "email": "newuser@email.ru",
                    "password": "pass"
                }
                """;

        mockMvc.perform(post("/api/v1/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void registerUserWithEmptyPassword() throws Exception {
        String json = """
                {
                    "email": "newuser@email.ru",
                    "password": ""
                }
                """;

        mockMvc.perform(post("/api/v1/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void updatePasswordWithInvalidEmail() throws Exception {
       String json = """
                {
                    "email": "newuseremail.ru",
                    "currentPassword": "password",
                    "newPassword": "newPassword"
                }
                """;

        mockMvc.perform(post("/api/v1/users/update/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void updatePasswordWithInvalidNewPassword() throws Exception {
        String json = """
                {
                    "email": "newuser@email.ru",
                    "currentPassword": "password",
                    "newPassword": "pass"
                }
                """;

        mockMvc.perform(post("/api/v1/users/update/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void updatePasswordWithEmptyEmail() throws Exception {
        String json = """
                {
                    "email": "",
                    "currentPassword": "password",
                    "newPassword": "newPassword"
                }
                """;

        mockMvc.perform(post("/api/v1/users/update/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void updatePasswordWithEmptyCurrentPassword() throws Exception {
        String json = """
                {
                    "email": "newuser@email.ru",
                    "currentPassword": "",
                    "newPassword": "newPassword"
                }
                """;

        mockMvc.perform(post("/api/v1/users/update/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void updatePasswordWithEmptyNewPassword() throws Exception {
        String json = """
                {
                    "email": "newuser@email.ru",
                    "currentPassword": "password",
                    "newPassword": ""
                }
                """;

        mockMvc.perform(post("/api/v1/users/update/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void registerUserWithExistingEmail() throws Exception {
        String email = "newuser@email.ru";
        String password = "password";

        String json = """
                {
                    "email": "newuser@email.ru",
                    "password": "password"
                }
                """;

        doThrow(new EmailAlreadyExistsException("Email already exists")).when(userService).registerUser(email, password);

        mockMvc.perform(post("/api/v1/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("Email already exists"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.path").value("/api/v1/users/register"));

        verify(userService).registerUser(email, password);
    }

    @Test
    void updatePasswordWithInvalidCurrentPassword() throws Exception {
        String email = "newuser@email.ru";
        String password = "password";
        String newPassword = "newPassword";

        String json = """
                {
                    "email": "newuser@email.ru",
                    "currentPassword": "password",
                    "newPassword": "newPassword"
                }
                """;

        doThrow(new InvalidCurrentPasswordException("Current password is incorrect")).when(userService).updatePassword(email, password, newPassword);

        mockMvc.perform(post("/api/v1/users/update/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Current password is incorrect"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.path").value("/api/v1/users/update/password"));

        verify(userService).updatePassword(email, password, newPassword);
    }

    @Test
    void updatePasswordWhenUserNotFound() throws Exception {
        String email = "newuser@email.ru";
        String password = "password";
        String newPassword = "newPassword";

        String json = """
                {
                    "email": "newuser@email.ru",
                    "currentPassword": "password",
                    "newPassword": "newPassword"
                }
                """;

        doThrow(new UserNotFoundException("User not found")).when(userService).updatePassword(email, password, newPassword);

        mockMvc.perform(post("/api/v1/users/update/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("User not found"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.path").value("/api/v1/users/update/password"));

        verify(userService).updatePassword(email, password, newPassword);
    }

    @Test
    void registerUserWithValidationErrorResponse() throws Exception {
        String json = """
                {
                    "email": "invalid-email",
                    "password": "password"
                }
                """;

        mockMvc.perform(post("/api/v1/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message", containsString("email")))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.path").value("/api/v1/users/register"));

        verifyNoInteractions(userService);
    }

    @Test
    void registerUserWithMalformedJson() throws Exception {
        String json = """
                {
                    "email": "newuser@email.ru",
                    "password":
                """;

        mockMvc.perform(post("/api/v1/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message")
                        .value("Invalid request body. Check JSON format and field types."))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.path").value("/api/v1/users/register"));

        verifyNoInteractions(userService);
    }

    @Test
    void registerUserWithUnexpectedException() throws Exception {
        String email = "newuser@email.ru";
        String password = "password";

        String json = """
                {
                    "email": "newuser@email.ru",
                    "password": "password"
                }
                """;

        doThrow(new RuntimeException("Internal database details"))
                .when(userService).registerUser(email, password);

        mockMvc.perform(post("/api/v1/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("Internal Server Error"))
                .andExpect(jsonPath("$.message").value("An unexpected error has occurred on the server."))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.path").value("/api/v1/users/register"));

        verify(userService).registerUser(email, password);
    }
}