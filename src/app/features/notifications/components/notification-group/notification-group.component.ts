import { Component, input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { NotificationGroupData } from '../../models/notification.model';
import { NotificationItemComponent } from '../notification-item/notification-item.component';

@Component({
  selector: 'app-notification-group',
  standalone: true,
  imports: [CommonModule, NotificationItemComponent],
  template: `
    <div class="notifications__group">
      <h3 class="notifications__group-title">{{ group().label }}</h3>
      <div class="notifications__group-items">
        @for (notif of group().items; track notif.id) {
          <app-notification-item [item]="notif" />
        }
      </div>
    </div>
  `,
  styleUrl: './notification-group.component.scss',
})
export class NotificationGroupComponent {
  readonly group = input.required<NotificationGroupData>();
}
