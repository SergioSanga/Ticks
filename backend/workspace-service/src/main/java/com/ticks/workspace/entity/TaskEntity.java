package com.ticks.workspace.entity;

import com.ticks.workspace.enums.TaskPriority;
import com.ticks.workspace.enums.TaskStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Entity
@SQLDelete(sql = "UPDATE tasks SET deleted = true WHERE id = ?")
@SQLRestriction("deleted = false")
@Table(name = "tasks", indexes = {
    @Index(name = "idx_tasks_workspace", columnList = "workspace_id"),
    @Index(name = "idx_tasks_status", columnList = "status"),
    @Index(name = "idx_tasks_due_date", columnList = "due_date"),
    @Index(name = "idx_tasks_code", columnList = "code"),
    @Index(name = "idx_tasks_workspace_code", columnList = "workspace_id, code")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_tasks_workspace_code", columnNames = {"workspace_id", "code"})
})
public class TaskEntity extends Audit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workspace_id", nullable = false)
    private WorkspaceEntity workspace;

    @Column(name = "channel_id")
    private UUID channelId;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Column(name = "message_id")
    private UUID messageId;

    @Column(nullable = false, length = 20)
    private String code;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TaskStatus status = TaskStatus.TODO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TaskPriority priority = TaskPriority.MEDIUM;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @OneToMany(mappedBy = "task", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<TaskAssigneeEntity> assignees = new HashSet<>();

    @OneToMany(mappedBy = "task", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<TaskLabelEntity> labels = new HashSet<>();

    @OneToMany(mappedBy = "task", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<TaskCommentEntity> comments = new HashSet<>();

    protected TaskEntity() {}

    public TaskEntity(WorkspaceEntity workspace, UUID createdBy, String title, String code) {
        this.workspace = workspace;
        this.createdBy = createdBy;
        this.title = title;
        this.code = code;
    }

    public TaskEntity(WorkspaceEntity workspace, UUID createdBy, String title) {
        this.workspace = workspace;
        this.createdBy = createdBy;
        this.title = title;
    }

    public UUID getId() { return id; }
    public WorkspaceEntity getWorkspace() { return workspace; }
    public UUID getChannelId() { return channelId; }
    public UUID getCreatedBy() { return createdBy; }
    public UUID getMessageId() { return messageId; }
    public String getCode() { return code; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public TaskStatus getStatus() { return status; }
    public TaskPriority getPriority() { return priority; }
    public LocalDate getDueDate() { return dueDate; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public Set<TaskAssigneeEntity> getAssignees() { return assignees; }
    public Set<TaskLabelEntity> getLabels() { return labels; }
    public Set<TaskCommentEntity> getComments() { return comments; }


    public void updateTitle(String title) { this.title = title; }
    public void updateDescription(String description) { this.description = description; }
    public void updateChannelId(UUID channelId) { this.channelId = channelId; }
    public void updateMessageId(UUID messageId) { this.messageId = messageId; }
    public void updateCode(String code) { this.code = code; }
    public void clearMessageLink() { this.channelId = null; this.messageId = null; }
    public void changeStatus(TaskStatus status) { this.status = status; }
    public void changePriority(TaskPriority priority) { this.priority = priority; }
    public void scheduleDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public void markCompleted() { this.completedAt = LocalDateTime.now(); this.status = TaskStatus.DONE; }

    public void addAssignee(TaskAssigneeEntity assignee) { this.assignees.add(assignee); }
    public void removeAssignee(TaskAssigneeEntity assignee) { this.assignees.remove(assignee); }
    public void addLabel(TaskLabelEntity label) { this.labels.add(label); }
    public void removeLabel(TaskLabelEntity label) { this.labels.remove(label); }
    public void addComment(TaskCommentEntity comment) { this.comments.add(comment); }
    public void removeComment(TaskCommentEntity comment) { this.comments.remove(comment); }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TaskEntity task = (TaskEntity) o;
        return id != null && Objects.equals(id, task.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }}
