export type NavigationItemStatus = 'online' | 'away' | 'offline' | null;

export interface NavigationItem {
  id: string;
  label: string;
  icon?: string;
  initials?: string;
  status?: NavigationItemStatus;
  badge?: number | string | null;
  unread?: boolean;
  disabled?: boolean;
}
