import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { PulseSegment } from './pulse-strip.model';

@Component({
  selector: 'app-pulse-strip',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './pulse-strip.component.html',
  styleUrl: './pulse-strip.component.scss',
})
export class PulseStripComponent {
  readonly segments = input.required<PulseSegment[]>();
}
