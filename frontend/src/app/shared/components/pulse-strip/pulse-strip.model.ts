export type PulseSegmentTone = 'pulse' | 'relay' | 'success' | 'warning' | 'open';

export interface PulseSegment {
  time: string;
  label: string;
  duration: string;
  tone: PulseSegmentTone;
}
