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

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "task_labels", indexes = {
    @Index(name = "idx_task_labels_task", columnList = "task_id")
})
public class TaskLabelEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id", nullable = false)
    private TaskEntity task;

    @Column(nullable = false, length = 50)
    private String label;

    @Column(length = 20)
    private String color;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public TaskLabelEntity() {}

    public TaskLabelEntity(TaskEntity task, String label, String color) {
        this.task = task;
        this.label = label;
        this.color = color;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public UUID getId() { return id; }
    public TaskEntity getTask() { return task; }
    public String getLabel() { return label; }
    public String getColor() { return color; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void updateLabel(String label) { this.label = label; }
    public void updateColor(String color) { this.color = color; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TaskLabelEntity taskLabel = (TaskLabelEntity) o;
        return id != null && Objects.equals(id, taskLabel.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
