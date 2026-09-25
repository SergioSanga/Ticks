export interface NotificationPreference {
  readonly workspaceId: string;
  readonly notifyOnReplies: boolean;
  readonly soundEnabled: boolean;
}

export interface UpdateNotificationPreferenceRequest {
  readonly notifyOnReplies?: boolean;
  readonly soundEnabled?: boolean;
}
