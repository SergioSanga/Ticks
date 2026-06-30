package com.ticks.auth.controller;

import com.ticks.auth.constant.ApiRoutes;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(ApiRoutes.API_INTERNAL + ApiRoutes.USERS)
public class InternalUserController {

    private final UserService userService;

    public InternalUserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping(ApiRoutes.USERS_BATCH)
    public ResponseEntity<List<UserResponse>> getUsersBatch(@RequestBody List<UUID> userIds) {
        List<UserResponse> users = userIds.stream()
                .map(userId -> {
                    try {
                        return userService.getUserById(userId);
                    } catch (Exception e) {
                        return null;
                    }
                })
                .filter(u -> u != null)
                .toList();
        return ResponseEntity.ok(users);
    }
}
