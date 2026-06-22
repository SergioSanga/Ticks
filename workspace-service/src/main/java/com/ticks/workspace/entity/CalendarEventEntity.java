package com.ticks.workspace.entity;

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
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "calendar_events", indexes = {
    @Index(name = "idx_calendar_events_workspace", columnList = "workspace_id"),
    @Index(name = "idx_calendar_events_start_time", columnList = "start_time")
})
public class CalendarEventEntity {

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

    @Column(nullable = false, length = 255)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 20)
    private EventType eventType = EventType.MEETING;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Column(length = 20)
    private String color;

    @Column(length = 255)
    private String location;

    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<EventAttendeeEntity> attendees = new HashSet<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public CalendarEventEntity() {}

    public CalendarEventEntity(WorkspaceEntity workspace, UUID createdBy, String title,
                        LocalDateTime startTime, LocalDateTime endTime) {
        this.workspace = workspace;
        this.createdBy = createdBy;
        this.title = title;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public UUID getId() { return id; }
    public WorkspaceEntity getWorkspace() { return workspace; }
    public UUID getChannelId() { return channelId; }
    public UUID getCreatedBy() { return createdBy; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public EventType getEventType() { return eventType; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public String getColor() { return color; }
    public String getLocation() { return location; }
    public Set<EventAttendeeEntity> getAttendees() { return attendees; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void updateTitle(String title) { this.title = title; }
    public void updateDescription(String description) { this.description = description; }
    public void updateChannelId(UUID channelId) { this.channelId = channelId; }
    public void changeType(EventType eventType) { this.eventType = eventType; }
    public void reschedule(LocalDateTime startTime, LocalDateTime endTime) {
        this.startTime = startTime;
        this.endTime = endTime;
    }
    public void updateColor(String color) { this.color = color; }
    public void updateLocation(String location) { this.location = location; }

    public void addAttendee(EventAttendeeEntity attendee) { this.attendees.add(attendee); }
    public void removeAttendee(EventAttendeeEntity attendee) { this.attendees.remove(attendee); }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CalendarEventEntity that = (CalendarEventEntity) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    public enum EventType {
        MEETING, DEADLINE, REMINDER
    }
}
