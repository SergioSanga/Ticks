import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  computed,
  input,
  model,
  signal,
  viewChild,
} from '@angular/core';

const BAR_COUNT = 28;
const SEEK_STEP_SECONDS = 5;

const clockOf = (seconds: number): string => {
  if (!Number.isFinite(seconds) || seconds < 0) return '0:00';
  const total = Math.floor(seconds);
  return `${Math.floor(total / 60)}:${(total % 60).toString().padStart(2, '0')}`;
};

@Component({
  selector: 'app-media-player',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './media-player.component.html',
  styleUrl: './media-player.component.scss',
})
export class MediaPlayerComponent {
  readonly type = input<'audio' | 'video'>('audio');
  readonly src = input<string | null>(null);
  readonly poster = input<string | null>(null);
  readonly playing = model(false);

  private readonly mediaRef = viewChild<ElementRef<HTMLMediaElement>>('media');
  private readonly position = signal(0);
  private readonly length = signal(0);

  readonly bars = computed(() =>
    Array.from({ length: BAR_COUNT }, (_, index) =>
      Math.round(6 + Math.abs(Math.sin((index + 1) * 1.7)) * 18)
    )
  );

  readonly percent = computed(() => {
    const total = this.length();
    return total > 0 ? Math.min(100, Math.round((this.position() / total) * 100)) : 0;
  });

  readonly playedBars = computed(() => Math.round((this.percent() / 100) * BAR_COUNT));

  readonly clock = computed(() =>
    this.position() > 0 || this.playing() ? clockOf(this.position()) : clockOf(this.length())
  );

  toggle(): void {
    const media = this.mediaRef()?.nativeElement;
    if (!media) return;
    if (media.paused) {
      void media.play();
    } else {
      media.pause();
    }
  }

  onLoadedMetadata(): void {
    const media = this.mediaRef()?.nativeElement;
    if (!media) return;
    if (media.duration === Infinity) {
      media.currentTime = Number.MAX_SAFE_INTEGER;
      return;
    }
    this.length.set(media.duration || 0);
  }

  onDurationChange(): void {
    const media = this.mediaRef()?.nativeElement;
    if (!media || media.duration === Infinity) return;
    this.length.set(media.duration || 0);
    if (media.currentTime > media.duration) {
      media.currentTime = 0;
      this.position.set(0);
    }
  }

  onTimeUpdate(): void {
    this.position.set(this.mediaRef()?.nativeElement.currentTime ?? 0);
  }

  onEnded(): void {
    this.playing.set(false);
    this.position.set(0);
  }

  seek(event: MouseEvent): void {
    const media = this.mediaRef()?.nativeElement;
    const total = this.length();
    const track = event.currentTarget as HTMLElement | null;
    if (!media || !total || !track?.clientWidth) return;
    const ratio = Math.min(Math.max(event.offsetX / track.clientWidth, 0), 1);
    media.currentTime = ratio * total;
    this.position.set(media.currentTime);
  }

  onSeekKey(event: KeyboardEvent): void {
    const media = this.mediaRef()?.nativeElement;
    const total = this.length();
    if (!media || !total) return;
    const delta =
      event.key === 'ArrowRight'
        ? SEEK_STEP_SECONDS
        : event.key === 'ArrowLeft'
          ? -SEEK_STEP_SECONDS
          : 0;
    if (delta === 0) return;
    event.preventDefault();
    media.currentTime = Math.min(Math.max(media.currentTime + delta, 0), total);
    this.position.set(media.currentTime);
  }
}
