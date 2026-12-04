import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { TimelineEntry } from './timeline.model';

@Component({
  selector: 'app-timeline',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './timeline.component.html',
  styleUrl: './timeline.component.scss',
})
export class TimelineComponent {
  readonly entries = input.required<TimelineEntry[]>();
}
