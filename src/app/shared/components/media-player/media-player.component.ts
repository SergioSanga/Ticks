import { ChangeDetectionStrategy, Component, computed, input, model } from '@angular/core';

@Component({
  selector: 'app-media-player',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './media-player.component.html',
  styleUrl: './media-player.component.scss',
})
export class MediaPlayerComponent {
  readonly type = input<'audio' | 'video'>('audio');
  readonly time = input('');
  readonly duration = input('');
  readonly poster = input<string | null>(null);
  readonly playing = model(false);

  readonly bars = computed(() =>
    Array.from({ length: 28 }, (_, index) =>
      Math.round(6 + Math.abs(Math.sin((index + 1) * 1.7)) * 18)
    )
  );

  toggle(): void {
    this.playing.update(value => !value);
  }
}
