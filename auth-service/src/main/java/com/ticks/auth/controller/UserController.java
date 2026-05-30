package com.ticks.auth.controller;

import com.ticks.auth.command.CommandInvoker;
import com.ticks.auth.constant.ApiRoutes;
import com.ticks.auth.command.ChangePasswordCommand;
import com.ticks.auth.command.CheckUsernameCommand;
import com.ticks.auth.command.DeleteUserCommand;
import com.ticks.auth.command.GetCurrentUserCommand;
import com.ticks.auth.command.UpdateUsernameCommand;
import com.ticks.auth.dto.request.ChangePasswordRequest;
import com.ticks.auth.dto.request.UpdateUsernameRequest;
import com.ticks.auth.dto.response.UsernameAvailabilityResponse;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.entity.User;
import com.ticks.auth.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiRoutes.USERS)
public class UserController {

    private final CommandInvoker commandInvoker;
    private final UserService userService;

    public UserController(CommandInvoker commandInvoker, UserService userService) {
        this.commandInvoker = commandInvoker;
        this.userService = userService;
    }

    @GetMapping(ApiRoutes.CHECK_USERNAME)
    public ResponseEntity<UsernameAvailabilityResponse> checkUsername(
            @RequestParam @NotBlank @Pattern(regexp = "^[a-zA-Z0-9_-]+$") String username) {
        UsernameAvailabilityResponse response = commandInvoker.execute(
                new CheckUsernameCommand(userService, username),
                "Check username availability");
        return ResponseEntity.ok(response);
    }

    @GetMapping(ApiRoutes.ME)
    public ResponseEntity<UserResponse> getCurrentUser(@AuthenticationPrincipal User user) {
        UserResponse response = commandInvoker.execute(
                new GetCurrentUserCommand(userService, user.getId()),
                "Get current user profile");
        return ResponseEntity.ok(response);
    }

    @PatchMapping(ApiRoutes.ME_USERNAME)
    public ResponseEntity<UserResponse> updateUsername(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody UpdateUsernameRequest request) {
        UserResponse response = commandInvoker.execute(
                new UpdateUsernameCommand(userService, user.getId(), request),
                "Update username");
        return ResponseEntity.ok(response);
    }

    @PatchMapping(ApiRoutes.ME_PASSWORD)
    public ResponseEntity<java.util.Map<String, String>> changePassword(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody ChangePasswordRequest request) {
        commandInvoker.execute(
                new ChangePasswordCommand(userService, user.getId(), request),
                "Change password");
        return ResponseEntity.ok(java.util.Map.of("message", "Password updated successfully"));
    }

    @DeleteMapping(ApiRoutes.ME)
    public ResponseEntity<Void> deleteUser(@AuthenticationPrincipal User user) {
        commandInvoker.execute(
                new DeleteUserCommand(userService, user.getId()),
                "Soft delete user");
        return ResponseEntity.noContent().build();
    }
}
