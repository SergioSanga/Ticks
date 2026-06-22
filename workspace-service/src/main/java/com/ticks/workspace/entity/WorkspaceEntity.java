package com.ticks.workspace.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Entity
@SQLDelete(sql = "UPDATE workspaces SET deleted = true WHERE id = ?")
@SQLRestriction("deleted = false")
@Table(name = "workspaces", indexes = {
        @Index(name = "idx_workspaces_slug", columnList = "slug"),
        @Index(name = "idx_workspaces_invite_code", columnList = "invite_code")
})
public class WorkspaceEntity extends Audit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 100)
    private String slug;

    @Column(length = 500)
    private String icon;

    @Column(name = "invite_code", unique = true, length = 20)
    private String inviteCode;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @OneToMany(mappedBy = "workspace", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<WorkspaceMemberEntity> members = new HashSet<>();

    protected WorkspaceEntity() {}

    public WorkspaceEntity(String name, String slug, String icon, String inviteCode, UUID createdBy) {
        this.name = name;
        this.slug = slug;
        this.icon = icon;
        this.inviteCode = inviteCode;
        this.createdBy = createdBy;
        this.ownerId = createdBy;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getSlug() { return slug; }
    public String getIcon() { return icon; }
    public String getInviteCode() { return inviteCode; }
    public UUID getCreatedBy() { return createdBy; }
    public UUID getOwnerId() { return ownerId; }
    public Set<WorkspaceMemberEntity> getMembers() { return members; }

    public void rename(String name) { this.name = name; }
    public void changeSlug(String slug) { this.slug = slug; }
    public void changeIcon(String icon) { this.icon = icon; }
    public void changeInviteCode(String inviteCode) { this.inviteCode = inviteCode; }
    public void transferOwnership(UUID newOwnerId) { this.ownerId = newOwnerId; }

    public void addMember(WorkspaceMemberEntity member) { this.members.add(member); }
    public void removeMember(WorkspaceMemberEntity member) { this.members.remove(member); }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        WorkspaceEntity workspace = (WorkspaceEntity) o;
        return id != null && Objects.equals(id, workspace.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}