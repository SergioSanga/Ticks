export const STORAGE_KEYS = {
  AUTH_TOKEN: 'auth_token',
  REFRESH_TOKEN: 'refresh_token',
  USER: 'user',
  REMEMBER_ME: 'remember_me',
  THEME: 'theme',
  LOCALE: 'locale',
  SELECTED_WORKSPACE_ID: 'selected_workspace_id',
  PENDING_VERIFICATION_EMAIL: 'pending_verification_email',
} as const;

export type StorageKey = (typeof STORAGE_KEYS)[keyof typeof STORAGE_KEYS];
