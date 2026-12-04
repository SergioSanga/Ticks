import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { TabItem } from './tab-list.model';

@Component({
  selector: 'app-tab-list',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './tab-list.component.html',
  styleUrl: './tab-list.component.scss',
})
export class TabListComponent {
  readonly tabs = input.required<TabItem[]>();
  readonly active = input.required<string>();
  readonly changed = output<string>();
}
