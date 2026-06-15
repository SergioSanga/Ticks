package com.ticks.auth.controller;

import com.ticks.auth.command.input.ChangePasswordInput;
import com.ticks.auth.command.input.UpdateUsernameInput;
import com.ticks.auth.command.user.ChangePasswordCommand;
import com.ticks.auth.command.user.CheckUsernameCommand;
import com.ticks.auth.command.user.DeleteUserCommand;
import com.ticks.auth.command.user.GetCurrentUserCommand;
import com.ticks.auth.command.user.UpdateUsernameCommand;
import com.ticks.auth.constant.ApiRoutes;
import com.ticks.auth.dto.request.ChangePasswordRequest;
import com.ticks.auth.dto.request.UpdateUsernameRequest;
import com.ticks.auth.dto.response.MessageResponse;
import com.ticks.auth.dto.response.UsernameAvailabilityResponse;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.dto.transfer.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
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

    private final CheckUsernameCommand checkUsernameCommand;
    private final GetCurrentUserCommand getCurrentUserCommand;
    private final UpdateUsernameCommand updateUsernameCommand;
    private final ChangePasswordCommand changePasswordCommand;
    private final DeleteUserCommand deleteUserCommand;
    private final MessageSource messageSource;

    public UserController(
            CheckUsernameCommand checkUsernameCommand,
            GetCurrentUserCommand getCurrentUserCommand,
            UpdateUsernameCommand updateUsernameCommand,
            ChangePasswordCommand changePasswordCommand,
            DeleteUserCommand deleteUserCommand,
            MessageSource messageSource) {
        this.checkUsernameCommand = checkUsernameCommand;
        this.getCurrentUserCommand = getCurrentUserCommand;
        this.updateUsernameCommand = updateUsernameCommand;
        this.changePasswordCommand = changePasswordCommand;
        this.deleteUserCommand = deleteUserCommand;
        this.messageSource = messageSource;
    }

    @GetMapping(ApiRoutes.CHECK_USERNAME)
    public ResponseEntity<UsernameAvailabilityResponse> checkUsername(
            @RequestParam @NotBlank @Pattern(regexp = "^[a-zA-Z0-9_-]+$") String username) {
        return ResponseEntity.ok(checkUsernameCommand.execute(username));
    }

    @GetMapping(ApiRoutes.ME)
    public ResponseEntity<UserResponse> getCurrentUser(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(getCurrentUserCommand.execute(user.id()));
    }

    @PatchMapping(ApiRoutes.ME_USERNAME)
    public ResponseEntity<UserResponse> updateUsername(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody UpdateUsernameRequest request) {
        return ResponseEntity.ok(updateUsernameCommand.execute(new UpdateUsernameInput(user.id(), request)));
    }

    @PatchMapping(ApiRoutes.ME_PASSWORD)
    public ResponseEntity<MessageResponse> changePassword(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ChangePasswordRequest request) {
        changePasswordCommand.execute(new ChangePasswordInput(user.id(), request));
        String message = messageSource.getMessage("success.password_updated", null,
                LocaleContextHolder.getLocale());
        return ResponseEntity.ok(new MessageResponse(message));
    }

    @DeleteMapping(ApiRoutes.ME)
    public ResponseEntity<Void> deleteUser(@AuthenticationPrincipal AuthenticatedUser user) {
        deleteUserCommand.execute(user.id());
        return ResponseEntity.noContent().build();
    }
}
