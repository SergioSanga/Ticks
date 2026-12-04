import { Injectable, signal } from '@angular/core';

const MIME_CANDIDATES: readonly string[] = [
  'audio/webm;codecs=opus',
  'audio/webm',
  'audio/mp4',
  'audio/mpeg',
];

const EXTENSIONS: Readonly<Record<string, string>> = {
  'audio/webm': 'webm',
  'audio/mp4': 'm4a',
  'audio/mpeg': 'mp3',
};

@Injectable({ providedIn: 'root' })
export class AudioRecorderService {
  private recorder: MediaRecorder | null = null;
  private stream: MediaStream | null = null;
  private chunks: Blob[] = [];
  private timer: ReturnType<typeof setInterval> | null = null;

  readonly recording = signal(false);
  readonly seconds = signal(0);

  get supported(): boolean {
    return typeof MediaRecorder !== 'undefined' && !!navigator.mediaDevices?.getUserMedia;
  }

  async start(): Promise<void> {
    if (this.recording()) return;
    this.stream = await navigator.mediaDevices.getUserMedia({ audio: true });
    this.chunks = [];
    this.recorder = new MediaRecorder(this.stream, this.recorderOptions());
    this.recorder.ondataavailable = event => {
      if (event.data.size > 0) this.chunks.push(event.data);
    };
    this.recorder.start();
    this.recording.set(true);
    this.seconds.set(0);
    this.timer = setInterval(() => this.seconds.update(value => value + 1), 1000);
  }

  async stop(): Promise<File | null> {
    const recorder = this.recorder;
    if (!recorder || !this.recording()) return null;

    const mimeType = (recorder.mimeType || 'audio/webm').split(';')[0];
    await new Promise<void>(resolve => {
      recorder.onstop = () => resolve();
      recorder.stop();
    });

    const blob = new Blob(this.chunks, { type: mimeType });
    this.teardown();
    if (!blob.size) return null;

    const extension = EXTENSIONS[mimeType] ?? 'webm';
    return new File([blob], `audio-${Date.now()}.${extension}`, { type: mimeType });
  }

  cancel(): void {
    if (this.recorder && this.recording()) {
      this.recorder.onstop = null;
      this.recorder.stop();
    }
    this.chunks = [];
    this.teardown();
  }

  private recorderOptions(): MediaRecorderOptions {
    const mimeType = MIME_CANDIDATES.find(candidate => MediaRecorder.isTypeSupported(candidate));
    return mimeType ? { mimeType } : {};
  }

  private teardown(): void {
    if (this.timer) {
      clearInterval(this.timer);
      this.timer = null;
    }
    this.stream?.getTracks().forEach(track => track.stop());
    this.stream = null;
    this.recorder = null;
    this.recording.set(false);
    this.seconds.set(0);
  }
}
