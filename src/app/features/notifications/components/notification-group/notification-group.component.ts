import { Component, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Notification, NotificationGroupData } from '../../models/notification.model';
import { NotificationItemComponent } from '../notification-item/notification-item.component';

@Component({
  selector: 'app-notification-group',
  standalone: true,
  imports: [CommonModule, NotificationItemComponent],
  templateUrl: './notification-group.component.html',
  styleUrl: './notification-group.component.scss',
})
export class NotificationGroupComponent {
  readonly group = input.required<NotificationGroupData>();
  readonly view = output<Notification>();
}
