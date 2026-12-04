import { Component, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Notification, NotificationGroupData } from '../../models/notification.model';
import { NotificationItemComponent } from '../notification-item/notification-item.component';
import { NotificationClusterComponent } from '../notification-cluster/notification-cluster.component';

const EMPTY_KEY_SET: ReadonlySet<string> = new Set<string>();

@Component({
  selector: 'app-notification-group',
  standalone: true,
  imports: [CommonModule, NotificationItemComponent, NotificationClusterComponent],
  templateUrl: './notification-group.component.html',
  styleUrl: './notification-group.component.scss',
})
export class NotificationGroupComponent {
  readonly group = input.required<NotificationGroupData>();
  readonly expandedKeys = input<ReadonlySet<string>>(EMPTY_KEY_SET);
  readonly view = output<Notification>();
  readonly toggled = output<string>();
  readonly markRead = output<readonly string[]>();

  isExpanded(key: string): boolean {
    return this.expandedKeys().has(key);
  }
}
