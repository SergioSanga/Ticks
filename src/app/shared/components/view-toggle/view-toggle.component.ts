import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { ViewOption } from './view-toggle.model';

@Component({
  selector: 'app-view-toggle',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './view-toggle.component.html',
  styleUrl: './view-toggle.component.scss',
})
export class ViewToggleComponent {
  readonly options = input.required<ViewOption[]>();
  readonly active = input.required<string>();
  readonly changed = output<string>();
}
