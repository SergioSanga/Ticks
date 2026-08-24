import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { ProgressMeterTone } from './progress-meter.model';

@Component({
  selector: 'app-progress-meter',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './progress-meter.component.html',
  styleUrl: './progress-meter.component.scss',
})
export class ProgressMeterComponent {
  readonly value = input.required<number>();
  readonly label = input('Progreso');
  readonly detail = input('');
  readonly tone = input<ProgressMeterTone>('pulse');
}
