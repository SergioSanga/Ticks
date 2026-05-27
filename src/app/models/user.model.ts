export interface User {
  id: string;
  username: string;
  email: string;
  name: string;
  avatarUrl?: string;
  status: UserStatus;
  createdAt: string;
  updatedAt: string;
}

export enum UserStatus {
  ONLINE = 'online',
  OFFLINE = 'offline',
  AWAY = 'away',
  DND = 'dnd',
}

export interface UserProfile extends User {
  bio?: string;
  timezone?: string;
  locale?: string;
}
