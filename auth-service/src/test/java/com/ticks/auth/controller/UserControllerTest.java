package com.ticks.auth.controller;

import com.ticks.auth.command.CommandInvoker;
import com.ticks.auth.dto.request.ChangePasswordRequest;
import com.ticks.auth.dto.request.UpdateUsernameRequest;
import com.ticks.auth.dto.response.UsernameAvailabilityResponse;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.entity.User;
import com.ticks.auth.exception.DuplicateResourceException;
import com.ticks.auth.exception.GlobalExceptionHandler;
import com.ticks.auth.exception.InvalidPasswordException;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@AutoConfigureMockMvc(addFilters = false)
@ContextConfiguration(classes = {UserController.class, GlobalExceptionHandler.class, CommandInvoker.class})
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
    void checkUsername_returns200_whenAvailable() throws Exception {
        when(userService.isUsernameAvailable("new_user")).thenReturn(new UsernameAvailabilityResponse(true));

        mockMvc.perform(get("/users/check-username")
                        .param("username", "new_user"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    void checkUsername_returns200_whenTaken() throws Exception {
        when(userService.isUsernameAvailable("taken_user")).thenReturn(new UsernameAvailabilityResponse(false));

        mockMvc.perform(get("/users/check-username")
                        .param("username", "taken_user"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));
    }

    @Test
    void checkUsername_invalidUsername_returns400() throws Exception {
        mockMvc.perform(get("/users/check-username")
                        .param("username", "bad user!"))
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

    @Test
    void changePassword_returns200() throws Exception {
        UUID userId = UUID.randomUUID();
        authenticateAs(userId);

        doNothing().when(userService).changePassword(eq(userId), any(ChangePasswordRequest.class));

        mockMvc.perform(patch("/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"oldPass123\",\"newPassword\":\"newPass456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Password updated successfully"));

        verify(userService).changePassword(eq(userId), any(ChangePasswordRequest.class));
    }

    @Test
    void changePassword_returns400_whenCurrentPasswordIncorrect() throws Exception {
        UUID userId = UUID.randomUUID();
        authenticateAs(userId);

        doThrow(new InvalidPasswordException("Current password is incorrect"))
                .when(userService).changePassword(eq(userId), any(ChangePasswordRequest.class));

        mockMvc.perform(patch("/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"wrongPass\",\"newPassword\":\"newPass456\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid password"))
                .andExpect(jsonPath("$.message").value("Current password is incorrect"));
    }

    @Test
    void changePassword_returns400_whenFieldsBlank() throws Exception {
        authenticateAs(UUID.randomUUID());

        mockMvc.perform(patch("/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"\",\"newPassword\":\"\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void changePassword_returns400_whenMissingBody() throws Exception {
        authenticateAs(UUID.randomUUID());

        mockMvc.perform(patch("/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }
}
