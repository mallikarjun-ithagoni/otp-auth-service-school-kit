package com.example.authservice;

import com.example.authservice.model.User;
import com.example.authservice.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(classes = AuthServiceApplication.class)
@AutoConfigureMockMvc
public class AuthServiceApplicationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserService userService;

    @Test
    void contextLoads() {
        assertNotNull(mockMvc);
    }

    @Test
    void signupSuccessReturnsCreated() throws Exception {
        when(userService.existsByPhone("9876543210")).thenReturn(false);
        when(userService.existsByEmail("john@example.com")).thenReturn(false);

        User createdUser = new User(
                "test-id",
                "9876543210",
                "John",
                "Doe",
                "hashedPassword",
                "john@example.com",
                false,
                null,
                "USER",
                Instant.now(),
                Instant.now()
        );
        when(userService.createUser(anyString(), anyString(), anyString(), anyString(), anyString()))
                .thenReturn(createdUser);

        mockMvc.perform(post("/auth/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "phone", "9876543210",
                                "firstName", "John",
                                "lastName", "Doe",
                                "email", "john@example.com",
                                "password", "Secret123!",
                                "confirmPassword", "Secret123!",
                                "otp", "123456"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value("test-id"))
                .andExpect(jsonPath("$.message").value("User created successfully"));
    }

    @Test
    void signupDuplicatePhoneReturnsConflict() throws Exception {
        when(userService.existsByPhone("9876543210")).thenReturn(true);

        mockMvc.perform(post("/auth/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "phone", "9876543210",
                                "firstName", "John",
                                "lastName", "Doe",
                                "email", "john@example.com",
                                "password", "Secret123!",
                                "confirmPassword", "Secret123!",
                                "otp", "123456"
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Phone already registered"));
    }

    @Test
    void signupInvalidPhoneReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/auth/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "phone", "123",
                                "firstName", "John",
                                "lastName", "Doe",
                                "email", "john@example.com",
                                "password", "Secret123!",
                                "confirmPassword", "Secret123!",
                                "otp", "123456"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void updateProfileSuccessReturnsOk() throws Exception {
        User existingUser = new User(
                "user-id",
                "9876543210",
                "John",
                "Doe",
                "hashedPassword",
                "john@example.com",
                false,
                null,
                "USER",
                Instant.now(),
                Instant.now()
        );

        when(userService.getUserById("user-id")).thenReturn(existingUser);
        when(userService.getUserIdByPhone("9876543211")).thenReturn(null);
        when(userService.getUserIdByEmail("john.doe@example.com")).thenReturn(null);
        when(userService.updateUser(any(User.class))).thenReturn(existingUser);

        mockMvc.perform(put("/auth/users/user-id")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "firstName", "John",
                                "lastName", "Doe",
                                "email", "john.doe@example.com",
                                "password", "Secret123!"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("User updated successfully"));
    }

    @Test
    void updateForgotPasswordSuccessReturnsOk() throws Exception {
        User existingUser = new User(
                "user-id",
                "9876543210",
                "John",
                "Doe",
                "hashedPassword",
                "john@example.com",
                false,
                null,
                "USER",
                Instant.now(),
                Instant.now()
        );

        when(userService.getUserById("user-id")).thenReturn(existingUser);
        when(userService.validateResetOtp("9876543210", "123456")).thenReturn(true);
        when(userService.updateUser(any(User.class))).thenReturn(existingUser);

        mockMvc.perform(put("/auth/users/user-id")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "password", "Secret123!",
                                "otp", "123456"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("User updated successfully"));
    }

    @Test
    void updateUserNotFoundReturnsNotFound() throws Exception {
        when(userService.getUserById("missing-id")).thenReturn(null);

        mockMvc.perform(put("/auth/users/missing-id")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "password", "Secret123!"
                        ))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void updateInvalidOtpReturnsBadRequest() throws Exception {
        User existingUser = new User(
                "user-id",
                "9876543210",
                "John",
                "Doe",
                "hashedPassword",
                "john@example.com",
                false,
                null,
                "USER",
                Instant.now(),
                Instant.now()
        );

        when(userService.getUserById("user-id")).thenReturn(existingUser);
        when(userService.validateResetOtp("9876543210", "000000")).thenReturn(false);

        mockMvc.perform(put("/auth/users/user-id")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "password", "Secret123!",
                                "otp", "000000"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void updateMissingPasswordReturnsBadRequest() throws Exception {
        User existingUser = new User(
                "user-id",
                "9876543210",
                "John",
                "Doe",
                "hashedPassword",
                "john@example.com",
                false,
                null,
                "USER",
                Instant.now(),
                Instant.now()
        );

        when(userService.getUserById("user-id")).thenReturn(existingUser);

        mockMvc.perform(put("/auth/users/user-id")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "firstName", "Jane"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }
}
