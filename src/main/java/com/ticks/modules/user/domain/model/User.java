package com.ticks.modules.user.domain.model;

import java.time.Instant;
import java.util.UUID;

public class User {

    private UUID id;
    private String username;
    private String email;
    private String password;
    private String displayName;
    private String avatarUrl;
    private UserStatus status;
    private Instant lastSeenAt;
    private Instant createdAt;
    private Instant updatedAt;

    public User() {
    }

    public User(UUID id, String username, String email, String password, String displayName) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.password = password;
        this.displayName = displayName;
        this.status = UserStatus.OFFLINE;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public static User create(String username, String email, String password, String displayName) {
        return new User(UUID.randomUUID(), username, email, password, displayName);
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public UserStatus getStatus() {
        return status;
    }

    public void setStatus(UserStatus status) {
        this.status = status;
    }

    public Instant getLastSeenAt() {
        return lastSeenAt;
    }

    public void setLastSeenAt(Instant lastSeenAt) {
        this.lastSeenAt = lastSeenAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public void goOnline() {
        this.status = UserStatus.ONLINE;
        this.lastSeenAt = Instant.now();
    }

    public void goOffline() {
        this.status = UserStatus.OFFLINE;
        this.lastSeenAt = Instant.now();
    }

    public void goAway() {
        this.status = UserStatus.AWAY;
    }

}
