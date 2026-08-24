import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { BannerTone } from './banner.model';

const TONE_ICONS: Record<BannerTone, string> = {
  info: 'alert',
  success: 'check',
  warning: 'alert',
  error: 'alert',
  pinned: 'pin',
};

@Component({
  selector: 'app-banner',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './banner.component.html',
  styleUrl: './banner.component.scss',
})
export class BannerComponent {
  readonly tone = input<BannerTone>('info');
  readonly message = input.required<string>();
  readonly clamp = input(false);

  readonly icon = computed(() => TONE_ICONS[this.tone()]);
}
