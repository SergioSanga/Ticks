package com.ticks.notification.entity;

import com.ticks.notification.constants.NotificationScheduleEnum;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Objects;
import java.util.UUID;

@Document(collection = "notification_preferences")
@CompoundIndex(name = "uk_notification_preference_user_workspace", def = "{'userId': 1, 'workspaceId': 1}", unique = true)
public class NotificationPreferenceEntity extends Audit {

    @Id
    private UUID id;

    @Indexed
    private UUID userId;

    private UUID workspaceId;

    private Boolean emailNotifications = true;

    private Boolean pushNotifications = true;

    private Boolean desktopNotifications = true;

    private Boolean soundEnabled = true;

    private Boolean notifyOnMentions = true;

    private Boolean notifyOnReplies = true;

    private Boolean notifyOnDm = true;

    private Boolean notifyOnReactions = false;

    private Boolean notifyOnKeywords = true;

    private NotificationScheduleEnum notificationSchedule = NotificationScheduleEnum.ALL_TIME;

    protected NotificationPreferenceEntity() {}

    public NotificationPreferenceEntity(UUID id, UUID userId, UUID workspaceId) {
        this.id = id;
        this.userId = userId;
        this.workspaceId = workspaceId;
    }

    public UUID getId() { return id; }

    public UUID getUserId() { return userId; }

    public UUID getWorkspaceId() { return workspaceId; }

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

    public NotificationScheduleEnum getNotificationSchedule() { return notificationSchedule; }
    public void setNotificationSchedule(NotificationScheduleEnum notificationSchedule) { this.notificationSchedule = notificationSchedule; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NotificationPreferenceEntity that = (NotificationPreferenceEntity) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }


}
