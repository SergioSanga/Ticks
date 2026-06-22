package com.ticks.workspace.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "workspace_members",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_workspace_user", columnNames = {"workspace_id", "user_id"})
    },
    indexes = {
        @Index(name = "idx_workspace_members_workspace", columnList = "workspace_id"),
        @Index(name = "idx_workspace_members_user", columnList = "user_id")
    }
)
public class WorkspaceMemberEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workspace_id", nullable = false)
    private WorkspaceEntity workspace;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id", nullable = false)
    private RoleEntity role;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Column(name = "joined_at", nullable = false, updatable = false)
    private LocalDateTime joinedAt;

    public WorkspaceMemberEntity() {}

    public WorkspaceMemberEntity(WorkspaceEntity workspace, UUID userId, RoleEntity role) {
        this.workspace = workspace;
        this.userId = userId;
        this.role = role;
    }

    @PrePersist
    protected void onCreate() {
        joinedAt = LocalDateTime.now();
    }

    public UUID getId() { return id; }
    public WorkspaceEntity getWorkspace() { return workspace; }
    public UUID getUserId() { return userId; }
    public RoleEntity getRole() { return role; }
    public Boolean getIsActive() { return isActive; }
    public LocalDateTime getJoinedAt() { return joinedAt; }

    public void assignRole(RoleEntity role) { this.role = role; }
    public void deactivate() { this.isActive = false; }
    public void activate() { this.isActive = true; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        WorkspaceMemberEntity that = (WorkspaceMemberEntity) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
