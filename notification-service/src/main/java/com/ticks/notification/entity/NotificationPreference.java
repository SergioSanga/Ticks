package com.ticks.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "notification_preferences", indexes = {
    @Index(name = "idx_notification_preferences_user", columnList = "user_id")
})
public class NotificationPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Column(name = "email_notifications", nullable = false)
    private Boolean emailNotifications = true;

    @Column(name = "push_notifications", nullable = false)
    private Boolean pushNotifications = true;

    @Column(name = "desktop_notifications", nullable = false)
    private Boolean desktopNotifications = true;

    @Column(name = "sound_enabled", nullable = false)
    private Boolean soundEnabled = true;

    @Column(name = "notify_on_mentions", nullable = false)
    private Boolean notifyOnMentions = true;

    @Column(name = "notify_on_replies", nullable = false)
    private Boolean notifyOnReplies = true;

    @Column(name = "notify_on_dm", nullable = false)
    private Boolean notifyOnDm = true;

    @Column(name = "notify_on_reactions", nullable = false)
    private Boolean notifyOnReactions = false;

    @Column(name = "notify_on_keywords", nullable = false)
    private Boolean notifyOnKeywords = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "notification_schedule", nullable = false, length = 20)
    private NotificationSchedule notificationSchedule = NotificationSchedule.ALL_TIME;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public NotificationPreference() {}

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
    public void setId(UUID id) { this.id = id; }

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }

    public Boolean getEmailNotifications() { return emailNotifications; }
    public void setEmailNotifications(Boolean emailNotifications) { this.emailNotifications = emailNotifications; }

    public Boolean getPushNotifications() { return pushNotifications; }
    public void setPushNotifications(Boolean pushNotifications) { this.pushNotifications = pushNotifications; }

    public Boolean getDesktopNotifications() { return desktopNotifications; }
    public void setDesktopNotifications(Boolean desktopNotifications) { this.desktopNotifications = desktopNotifications; }

    public Boolean getSoundEnabled() { return soundEnabled; }
    public void setSoundEnabled(Boolean soundEnabled) { this.soundEnabled = soundEnabled; }

    public Boolean getNotifyOnMentions() { return notifyOnMentions; }
    public void setNotifyOnMentions(Boolean notifyOnMentions) { this.notifyOnMentions = notifyOnMentions; }

    public Boolean getNotifyOnReplies() { return notifyOnReplies; }
    public void setNotifyOnReplies(Boolean notifyOnReplies) { this.notifyOnReplies = notifyOnReplies; }

    public Boolean getNotifyOnDm() { return notifyOnDm; }
    public void setNotifyOnDm(Boolean notifyOnDm) { this.notifyOnDm = notifyOnDm; }

    public Boolean getNotifyOnReactions() { return notifyOnReactions; }
    public void setNotifyOnReactions(Boolean notifyOnReactions) { this.notifyOnReactions = notifyOnReactions; }

    public Boolean getNotifyOnKeywords() { return notifyOnKeywords; }
    public void setNotifyOnKeywords(Boolean notifyOnKeywords) { this.notifyOnKeywords = notifyOnKeywords; }

    public NotificationSchedule getNotificationSchedule() { return notificationSchedule; }
    public void setNotificationSchedule(NotificationSchedule notificationSchedule) { this.notificationSchedule = notificationSchedule; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NotificationPreference that = (NotificationPreference) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    public enum NotificationSchedule {
        ALL_TIME, CUSTOM, DND
    }
}
