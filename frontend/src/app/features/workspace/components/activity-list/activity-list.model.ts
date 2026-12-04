export type ActivityTone = 'pulse' | 'relay' | 'success' | 'warning';

export interface ActivityItem {
  id: number;
  person: string;
  action: string;
  target: string;
  time: string;
  tone: ActivityTone;
}
