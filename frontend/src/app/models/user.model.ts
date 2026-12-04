export interface User {
  id: string;
  username: string;
  email: string;
  name: string;
  avatarUrl?: string;
  status: UserStatus;
  roleName?: string;
  phone?: string;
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

export interface UpdateUsernameRequest {
  username: string;
}

export interface UpdateStatusRequest {
  status: UserStatus;
}
