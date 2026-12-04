import { UserStatus } from '../../../models';

export enum AvatarColor {
  Blurple = 'blurple',
  Green = 'green',
  Amber = 'amber',
  Red = 'red',
}

export enum RailDestination {
  Workspaces = 'workspaces',
  DirectMessages = 'direct-messages',
  Channels = 'channels',
  Tasks = 'tasks',
  Members = 'members',
  Files = 'files',
  Notifications = 'notifications',
  Calendar = 'calendar',
}

export interface RailItem {
  readonly id: RailDestination;
  readonly icon: string;
  readonly label: string;
  readonly badge?: number;
  readonly route: string;
}

export interface WorkspaceSummary {
  readonly name: string;
  readonly initial: string;
  readonly memberCount: number;
}

export interface MemberAvatar {
  readonly initials: string;
  readonly color: AvatarColor;
  readonly status?: UserStatus;
}
