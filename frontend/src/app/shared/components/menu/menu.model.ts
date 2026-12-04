export type MenuItemTone = 'default' | 'accent' | 'danger';

export interface MenuItem {
  id: string;
  label: string;
  icon?: string;
  tone?: MenuItemTone;
}
