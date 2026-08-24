import { ChangeDetectionStrategy, Component, input, model, output } from '@angular/core';
import { MenuItem } from './menu.model';

@Component({
  selector: 'app-menu',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './menu.component.html',
  styleUrl: './menu.component.scss',
})
export class MenuComponent {
  readonly items = input.required<MenuItem[]>();
  readonly triggerIcon = input('more');
  readonly align = input<'start' | 'end'>('start');
  readonly isOpen = model(false);
  readonly selected = output<string>();

  itemClasses(item: MenuItem): string {
    const classes = ['syn-menu__item'];
    if (item.tone && item.tone !== 'default') {
      classes.push(`syn-menu__item--${item.tone}`);
    }
    return classes.join(' ');
  }

  select(id: string): void {
    this.isOpen.set(false);
    this.selected.emit(id);
  }

  onToggle(event: Event): void {
    this.isOpen.set((event.target as HTMLDetailsElement).open);
  }
}
