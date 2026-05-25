package com.ticks.auth.controller;

import com.ticks.auth.dto.request.UpdateUsernameRequest;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.entity.User;
import com.ticks.auth.exception.DuplicateResourceException;
import com.ticks.auth.exception.GlobalExceptionHandler;
import com.ticks.auth.exception.UserAlreadyDeletedException;
import com.ticks.auth.service.UserService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@AutoConfigureMockMvc(addFilters = false)
@ContextConfiguration(classes = {UserController.class, GlobalExceptionHandler.class})
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createUser_returns201() throws Exception {
        UUID userId = UUID.randomUUID();
        UserResponse response = new UserResponse(
                userId, "john_doe", "john@test.com", "John Doe",
                null, "OFFLINE", LocalDateTime.now(), LocalDateTime.now()
        );

        when(userService.createUser(any())).thenReturn(response);

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"john_doe\",\"email\":\"john@test.com\",\"password\":\"12345678\",\"name\":\"John Doe\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(userId.toString()))
                .andExpect(jsonPath("$.username").value("john_doe"))
                .andExpect(jsonPath("$.email").value("john@test.com"));
    }

    @Test
    void createUser_duplicateUsername_returns409() throws Exception {
        when(userService.createUser(any()))
                .thenThrow(new DuplicateResourceException("Username", "john_doe"));

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"john_doe\",\"email\":\"john@test.com\",\"password\":\"12345678\",\"name\":\"John Doe\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("Username already exists: john_doe"));
    }

    @Test
    void createUser_duplicateEmail_returns409() throws Exception {
        when(userService.createUser(any()))
                .thenThrow(new DuplicateResourceException("Email", "john@test.com"));

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"jane_doe\",\"email\":\"john@test.com\",\"password\":\"12345678\",\"name\":\"Jane Doe\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("Email already exists: john@test.com"));
    }

    @Test
    void createUser_invalidUsername_returns400() throws Exception {
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"bad user!\",\"email\":\"john@test.com\",\"password\":\"12345678\",\"name\":\"John\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createUser_shortPassword_returns400() throws Exception {
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"john_doe\",\"email\":\"john@test.com\",\"password\":\"123\",\"name\":\"John\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createUser_missingFields_returns400() throws Exception {
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"john_doe\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateUsername_returns200() throws Exception {
        UUID userId = UUID.randomUUID();
        UserResponse response = new UserResponse(
                userId, "new_username", "user@test.com", "Test User",
                null, "OFFLINE", LocalDateTime.now(), LocalDateTime.now()
        );

        when(userService.updateUsername(eq(userId), any(UpdateUsernameRequest.class))).thenReturn(response);

        User user = new User();
        user.setId(userId);
        user.setUsername("old_username");
        var auth = new UsernamePasswordAuthenticationToken(user, null, Collections.emptyList());
        SecurityContextHolder.getContext().setAuthentication(auth);

        mockMvc.perform(patch("/users/me/username")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"new_username\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("new_username"))
                .andExpect(jsonPath("$.id").value(userId.toString()));
    }

    @Test
    void updateUsername_duplicate_returns409() throws Exception {
        UUID userId = UUID.randomUUID();
        when(userService.updateUsername(eq(userId), any(UpdateUsernameRequest.class)))
                .thenThrow(new DuplicateResourceException("Username", "taken"));

        User user = new User();
        user.setId(userId);
        var auth = new UsernamePasswordAuthenticationToken(user, null, Collections.emptyList());
        SecurityContextHolder.getContext().setAuthentication(auth);

        mockMvc.perform(patch("/users/me/username")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"taken\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Conflict"));
    }

    @Test
    void updateUsername_invalidUsername_returns400() throws Exception {
        mockMvc.perform(patch("/users/me/username")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"bad user!\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateUsername_blankUsername_returns400() throws Exception {
        mockMvc.perform(patch("/users/me/username")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    private void authenticateAs(UUID userId) {
        User user = new User();
        user.setId(userId);
        var auth = new UsernamePasswordAuthenticationToken(user, null, Collections.emptyList());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    void deleteUser_returns204() throws Exception {
        UUID userId = UUID.randomUUID();
        authenticateAs(userId);

        doNothing().when(userService).softDeleteUser(userId);

        mockMvc.perform(delete("/users/me"))
                .andExpect(status().isNoContent());

        verify(userService).softDeleteUser(userId);
    }

    @Test
    void deleteUser_returns400_whenNotFound() throws Exception {
        UUID userId = UUID.randomUUID();
        authenticateAs(userId);

        doThrow(new IllegalArgumentException("User not found: " + userId))
                .when(userService).softDeleteUser(userId);

        mockMvc.perform(delete("/users/me"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteUser_returns409_whenAlreadyDeleted() throws Exception {
        UUID userId = UUID.randomUUID();
        authenticateAs(userId);

        doThrow(new UserAlreadyDeletedException(userId))
                .when(userService).softDeleteUser(userId);

        mockMvc.perform(delete("/users/me"))
                .andExpect(status().isConflict());
    }


}
