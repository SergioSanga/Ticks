export type TimelineIndicator = 'active' | 'away' | 'offline' | 'unread';

export interface TimelineEntry {
  id: string;
  time: string;
  title: string;
  indicator?: TimelineIndicator;
}
