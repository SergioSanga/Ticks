package com.ticks.auth.controller;

import com.ticks.auth.command.ChangePasswordCommand;
import com.ticks.auth.command.CheckUsernameCommand;
import com.ticks.auth.command.CommandBus;
import com.ticks.auth.command.DeleteUserCommand;
import com.ticks.auth.command.GetCurrentUserCommand;
import com.ticks.auth.command.UpdateUsernameCommand;
import com.ticks.auth.constant.ApiRoutes;
import com.ticks.auth.dto.request.ChangePasswordRequest;
import com.ticks.auth.dto.request.UpdateUsernameRequest;
import com.ticks.auth.dto.response.UsernameAvailabilityResponse;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.entity.User;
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

import java.util.Map;

@RestController
@RequestMapping(ApiRoutes.USERS)
public class UserController {

    private final CommandBus commandBus;

    public UserController(CommandBus commandBus) {
        this.commandBus = commandBus;
    }

    @GetMapping(ApiRoutes.CHECK_USERNAME)
    public ResponseEntity<UsernameAvailabilityResponse> checkUsername(
            @RequestParam @NotBlank @Pattern(regexp = "^[a-zA-Z0-9_-]+$") String username) {
        return ResponseEntity.ok(commandBus.send(new CheckUsernameCommand(username)));
    }

    @GetMapping(ApiRoutes.ME)
    public ResponseEntity<UserResponse> getCurrentUser(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(commandBus.send(new GetCurrentUserCommand(user.getId())));
    }

    @PatchMapping(ApiRoutes.ME_USERNAME)
    public ResponseEntity<UserResponse> updateUsername(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody UpdateUsernameRequest request) {
        return ResponseEntity.ok(commandBus.send(new UpdateUsernameCommand(user.getId(), request)));
    }

    @PatchMapping(ApiRoutes.ME_PASSWORD)
    public ResponseEntity<Map<String, String>> changePassword(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody ChangePasswordRequest request) {
        commandBus.send(new ChangePasswordCommand(user.getId(), request));
        return ResponseEntity.ok(Map.of("message", "Password updated successfully"));
    }

    @DeleteMapping(ApiRoutes.ME)
    public ResponseEntity<Void> deleteUser(@AuthenticationPrincipal User user) {
        commandBus.send(new DeleteUserCommand(user.getId()));
        return ResponseEntity.noContent().build();
    }
}
