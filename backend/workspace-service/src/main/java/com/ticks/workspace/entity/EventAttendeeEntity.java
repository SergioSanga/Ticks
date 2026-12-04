package com.ticks.workspace.entity;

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
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "event_attendees",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_event_user", columnNames = {"event_id", "user_id"})
    },
    indexes = {
        @Index(name = "idx_event_attendees_event", columnList = "event_id"),
        @Index(name = "idx_event_attendees_user", columnList = "user_id")
    }
)
public class EventAttendeeEntity extends Audit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", nullable = false)
    private CalendarEventEntity event;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AttendeeStatus status = AttendeeStatus.PENDING;

    protected EventAttendeeEntity() {}

    public EventAttendeeEntity(CalendarEventEntity event, UUID userId) {
        this.event = event;
        this.userId = userId;
    }

    public UUID getId() { return id; }
    public CalendarEventEntity getEvent() { return event; }
    public UUID getUserId() { return userId; }
    public AttendeeStatus getStatus() { return status; }


    public void changeStatus(AttendeeStatus status) { this.status = status; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        EventAttendeeEntity that = (EventAttendeeEntity) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    public enum AttendeeStatus {
        PENDING, ACCEPTED, DECLINED
    }
}
