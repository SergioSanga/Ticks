export type NavigationItemStatus = 'online' | 'away' | 'dnd' | 'offline' | null;

export type NavigationItemColor = 'relay' | 'pulse' | 'go' | 'risk' | 'danger';

export interface NavigationItem {
  id: string;
  label: string;
  icon?: string;
  initials?: string;
  color?: NavigationItemColor;
  status?: NavigationItemStatus;
  badge?: number | string | null;
  unread?: boolean;
  muted?: boolean;
  disabled?: boolean;
}
