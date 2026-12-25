package ru.javarush.app.user.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.javarush.app.exception.GlobalExceptionHandler;
import ru.javarush.app.security.jwt.JwtAuthenticationFilter;
import ru.javarush.app.testconfig.TestSecurityConfig;
import ru.javarush.app.user.exception.EmailAlreadyExistsException;
import ru.javarush.app.user.exception.InvalidCurrentPasswordException;
import ru.javarush.app.user.service.UserService;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = UserController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = ru.javarush.app.security.jwt.JwtAuthenticationFilter.class
        )
)
@Import({GlobalExceptionHandler.class, TestSecurityConfig.class})
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;


    @Test
    void registerUserSuccess() throws Exception {
        String json = """
                {
                    "email":"newuser@email.ru",
                    "password":"password"
                }
                """;

        mockMvc.perform(post("/api/v1/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated());

        verify(userService).registerUser("newuser@email.ru", "password");
    }

    @Test
    void registerUserWithInvalidEmail() throws Exception {
        String json = """
                {
                    "email":"invalid-email",
                    "password":"password"
                }
                """;

        mockMvc.perform(post("/api/v1/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void registerUserWithShortPassword() throws Exception {
        String json = """
                {
                    "email":"newuser@email.ru",
                    "password":"short"
                }
                """;

        mockMvc.perform(post("/api/v1/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void registerUserWithExistingEmail() throws Exception {
        doThrow(new EmailAlreadyExistsException("Email already exists"))
                .when(userService).registerUser("newuser@email.ru", "password");

        String json = """
                {
                    "email":"newuser@email.ru",
                    "password":"password"
                }
                """;

        mockMvc.perform(post("/api/v1/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void updatePasswordSuccessUsesAuthenticatedPrincipal() throws Exception {
        String json = """
                {
                    "currentPassword":"oldPassword",
                    "newPassword":"newPassword"
                }
                """;

        mockMvc.perform(post("/api/v1/users/me/password")
                        .with(user("newuser@email.ru"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isNoContent());

        verify(userService).updatePassword("newuser@email.ru", "oldPassword", "newPassword");
    }

    @Test
    void updatePasswordDoesNotAcceptEmailFromRequest() throws Exception {
        String json = """
                {
                    "email":"victim@email.ru",
                    "currentPassword":"oldPassword",
                    "newPassword":"newPassword"
                }
                """;

        mockMvc.perform(post("/api/v1/users/me/password")
                        .with(user("newuser@email.ru"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isNoContent());

        verify(userService).updatePassword("newuser@email.ru", "oldPassword", "newPassword");
    }

    @Test
    void updatePasswordWithShortNewPassword() throws Exception {
        String json = """
                {
                    "currentPassword":"oldPassword",
                    "newPassword":"short"
                }
                """;

        mockMvc.perform(post("/api/v1/users/me/password")
                        .with(user("newuser@email.ru"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void updatePasswordWithEmptyCurrentPassword() throws Exception {
        String json = """
                {
                    "currentPassword":"",
                    "newPassword":"newPassword"
                }
                """;

        mockMvc.perform(post("/api/v1/users/me/password")
                        .with(user("newuser@email.ru"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void updatePasswordWithWrongCurrentPassword() throws Exception {
        doThrow(new InvalidCurrentPasswordException("Current password is incorrect"))
                .when(userService).updatePassword("newuser@email.ru", "wrongPassword", "newPassword");

        String json = """
                {
                    "currentPassword":"wrongPassword",
                    "newPassword":"newPassword"
                }
                """;

        mockMvc.perform(post("/api/v1/users/me/password")
                        .with(user("newuser@email.ru"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Current password is incorrect"))
                .andExpect(jsonPath("$.path").value("/api/v1/users/me/password"));
    }

    @Test
    void registerUserValidationErrorResponse() throws Exception {
        String json = """
                {
                    "email":"invalid-email",
                    "password":"password"
                }
                """;

        mockMvc.perform(post("/api/v1/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message", containsString("email")))
                .andExpect(jsonPath("$.path").value("/api/v1/users/register"));
    }
}
