import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { CalendarDay } from './mini-calendar.model';

@Component({
  selector: 'app-mini-calendar',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './mini-calendar.component.html',
  styleUrl: './mini-calendar.component.scss',
})
export class MiniCalendarComponent {
  readonly month = input('Agosto 2026');
  readonly days = input.required<CalendarDay[]>();
  readonly selected = output<number>();
}
