import { Component, input } from '@angular/core';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-notifications-empty',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="notifications__empty">
      <div class="notifications__empty-icon">
        <i class="syn-icon-bell" aria-hidden="true"></i>
      </div>
      <h3 class="notifications__empty-title">{{ title() }}</h3>
      <p class="notifications__empty-desc">{{ desc() }}</p>
    </div>
  `,
  styleUrl: './notifications-empty.component.scss',
})
export class NotificationsEmptyComponent {
  readonly title = input<string>('Sin notificaciones');
  readonly desc = input<string>('No tienes notificaciones en esta categoría.');
}
