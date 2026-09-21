export interface NotificationPreference {
  readonly workspaceId: string;
  readonly notifyOnReplies: boolean;
}

export interface UpdateNotificationPreferenceRequest {
  readonly notifyOnReplies: boolean;
}
