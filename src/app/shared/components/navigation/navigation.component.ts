import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { NavigationItem, NavigationItemStatus } from './navigation.model';

@Component({
  selector: 'app-navigation',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './navigation.component.html',
  styleUrl: './navigation.component.scss',
})
export class NavigationComponent {
  readonly items = input.required<NavigationItem[]>();
  readonly mode = input<'list' | 'tabs'>('list');
  readonly size = input<'sm' | 'md' | 'lg'>('md');
  readonly heading = input<string | null>(null);
  readonly active = input<string | null>(null);
  readonly selected = output<string>();

  itemClasses(item: NavigationItem): string {
    const classes = ['syn-navigation'];
    if (this.mode() === 'tabs') {
      classes.push('syn-navigation--tab');
    } else {
      classes.push(`syn-navigation--${item.initials ? 'dm' : 'nav'}-item`);
      classes.push(`syn-navigation--${this.size()}`);
      if (this.active() === item.id) {
        classes.push('syn-navigation--active');
      }
      if (item.muted) {
        classes.push('syn-navigation--muted');
      }
      if (item.unread) {
        classes.push('syn-navigation--unread');
      }
    }
    return classes.join(' ');
  }

  statusClass(status: NavigationItemStatus): string {
    return status ? `syn-navigation__status--${status}` : '';
  }

  avatarClass(item: NavigationItem): string {
    return `syn-navigation__avatar--${item.color ?? 'relay'}`;
  }
}
