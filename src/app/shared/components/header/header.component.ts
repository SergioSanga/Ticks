import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { HeaderTab } from './header.model';

@Component({
  selector: 'app-header',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './header.component.html',
  styleUrl: './header.component.scss',
})
export class HeaderComponent {
  readonly variant = input<'app' | 'channel' | 'module' | 'info'>('channel');
  readonly size = input<'sm' | 'md' | 'lg'>('md');
  readonly icon = input<string | null>(null);
  readonly title = input<string | null>(null);
  readonly subtitle = input<string | null>(null);
  readonly disabled = input(false);
  readonly tabs = input<HeaderTab[]>([]);
  readonly activeTab = input<string | null>(null);
  readonly tabSelected = output<string>();
}
