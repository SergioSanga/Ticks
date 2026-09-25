import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  HostListener,
  inject,
  input,
  model,
  output,
} from '@angular/core';
import { MenuItem } from './menu.model';

@Component({
  selector: 'app-menu',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './menu.component.html',
  styleUrl: './menu.component.scss',
})
export class MenuComponent {
  private readonly el = inject(ElementRef);

  readonly items = input.required<MenuItem[]>();
  readonly triggerIcon = input<string | null>('more');
  readonly triggerVariant = input<'icon' | 'pill'>('icon');
  readonly triggerLabel = input('Abrir menú');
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

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    if (!this.isOpen()) return;
    const target = event.target as HTMLElement;
    if (!this.el.nativeElement.contains(target)) {
      this.isOpen.set(false);
    }
  }

  @HostListener('document:keydown.escape')
  onEscape(): void {
    this.isOpen.set(false);
  }
}
