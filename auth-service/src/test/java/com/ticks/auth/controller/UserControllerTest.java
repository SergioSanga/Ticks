package com.ticks.auth.controller;

import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.exception.DuplicateResourceException;
import com.ticks.auth.exception.GlobalExceptionHandler;
import com.ticks.auth.service.UserService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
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
}
