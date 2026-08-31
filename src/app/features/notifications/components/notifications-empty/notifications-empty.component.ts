import { Component, input } from '@angular/core';

@Component({
  selector: 'app-notifications-empty',
  standalone: true,
  templateUrl: './notifications-empty.component.html',
  styleUrl: './notifications-empty.component.scss',
})
export class NotificationsEmptyComponent {
  readonly title = input<string>('Sin notificaciones');
  readonly desc = input<string>('No tienes notificaciones en esta categoría.');
}
