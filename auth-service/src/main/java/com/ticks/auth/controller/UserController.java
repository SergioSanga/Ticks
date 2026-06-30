package com.ticks.auth.controller;

import com.ticks.auth.command.input.ChangePasswordInput;
import com.ticks.auth.command.input.UpdateStatusInput;
import com.ticks.auth.command.input.UpdateUsernameInput;
import com.ticks.auth.command.user.ChangePasswordCommand;
import com.ticks.auth.command.user.CheckUsernameCommand;
import com.ticks.auth.command.user.DeleteUserCommand;
import com.ticks.auth.command.user.GetCurrentUserCommand;
import com.ticks.auth.command.user.UpdateStatusCommand;
import com.ticks.auth.command.user.UpdateUsernameCommand;
import com.ticks.auth.config.OpenApiConfig;
import com.ticks.auth.constant.ApiRoutes;
import com.ticks.auth.dto.request.ChangePasswordRequest;
import com.ticks.auth.dto.request.UpdateStatusRequest;
import com.ticks.auth.dto.request.UpdateUsernameRequest;
import com.ticks.auth.dto.response.MessageResponse;
import com.ticks.auth.dto.response.UsernameAvailabilityResponse;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.dto.transfer.AuthenticatedUser;
import com.ticks.auth.i18n.MessageManager;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Users", description = "User profile management endpoints")
@SecurityRequirement(name = OpenApiConfig.BEARER_SECURITY_SCHEME)
public class UserController {

    private final CheckUsernameCommand checkUsernameCommand;
    private final GetCurrentUserCommand getCurrentUserCommand;
    private final UpdateUsernameCommand updateUsernameCommand;
    private final UpdateStatusCommand updateStatusCommand;
    private final ChangePasswordCommand changePasswordCommand;
    private final DeleteUserCommand deleteUserCommand;
    private final MessageManager messageManager;

    public UserController(
            CheckUsernameCommand checkUsernameCommand,
            GetCurrentUserCommand getCurrentUserCommand,
            UpdateUsernameCommand updateUsernameCommand,
            UpdateStatusCommand updateStatusCommand,
            ChangePasswordCommand changePasswordCommand,
            DeleteUserCommand deleteUserCommand,
            MessageManager messageManager) {
        this.checkUsernameCommand = checkUsernameCommand;
        this.getCurrentUserCommand = getCurrentUserCommand;
        this.updateUsernameCommand = updateUsernameCommand;
        this.updateStatusCommand = updateStatusCommand;
        this.changePasswordCommand = changePasswordCommand;
        this.deleteUserCommand = deleteUserCommand;
        this.messageManager = messageManager;
    }

    @GetMapping(ApiRoutes.CHECK_USERNAME)
    @Operation(summary = "Check username availability")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Username checked successfully")
    })
    public ResponseEntity<UsernameAvailabilityResponse> checkUsername(
            @Parameter(in = ParameterIn.QUERY, description = "Username to check", required = true)
            @RequestParam @NotBlank @Pattern(regexp = "^[a-zA-Z0-9_-]+$") String username) {
        return ResponseEntity.ok(checkUsernameCommand.execute(username));
    }

    @GetMapping(ApiRoutes.ME)
    @Operation(summary = "Get current authenticated user profile")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "User profile returned")
    })
    public ResponseEntity<UserResponse> getCurrentUser(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(getCurrentUserCommand.execute(user.id()));
    }

    @PatchMapping(ApiRoutes.ME_USERNAME)
    @Operation(summary = "Update username")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Username updated successfully"),
        @ApiResponse(responseCode = "409", description = "Username already taken")
    })
    public ResponseEntity<UserResponse> updateUsername(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody UpdateUsernameRequest request) {
        return ResponseEntity.ok(updateUsernameCommand.execute(new UpdateUsernameInput(user.id(), request)));
    }

    @PatchMapping(ApiRoutes.ME_PASSWORD)
    @Operation(summary = "Change password")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Password changed successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid current password")
    })
    public ResponseEntity<MessageResponse> changePassword(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ChangePasswordRequest request) {
        changePasswordCommand.execute(new ChangePasswordInput(user.id(), request));
        String message = messageManager.getMessage("success.password_updated");
        return ResponseEntity.ok(new MessageResponse(message));
    }

    @PatchMapping(ApiRoutes.ME_STATUS)
    @Operation(summary = "Update user status (ONLINE, AWAY, OFFLINE)")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Status updated successfully")
    })
    public ResponseEntity<UserResponse> updateStatus(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody UpdateStatusRequest request) {
        return ResponseEntity.ok(updateStatusCommand.execute(new UpdateStatusInput(user.id(), request)));
    }

    @DeleteMapping(ApiRoutes.ME)
    @Operation(summary = "Delete own account (soft delete)")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Account deleted successfully")
    })
    public ResponseEntity<Void> deleteUser(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser user) {
        deleteUserCommand.execute(user.id());
        return ResponseEntity.noContent().build();
    }
}
