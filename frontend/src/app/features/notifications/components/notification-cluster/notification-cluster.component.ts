import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Notification, NotificationCluster } from '../../models/notification.model';
import { NotificationItemComponent } from '../notification-item/notification-item.component';
import { ButtonComponent } from '../../../../shared/components/button/button.component';

@Component({
  selector: 'app-notification-cluster',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [CommonModule, NotificationItemComponent, ButtonComponent],
  templateUrl: './notification-cluster.component.html',
  styleUrl: './notification-cluster.component.scss',
})
export class NotificationClusterComponent {
  readonly cluster = input.required<NotificationCluster>();
  readonly expanded = input(false);
  readonly view = output<Notification>();
  readonly toggled = output<void>();
  readonly markRead = output<readonly string[]>();

  readonly remainingItems = computed(() => this.cluster().items.slice(1));
  readonly unreadIds = computed(() =>
    this.cluster()
      .items.filter(item => !item.read)
      .map(item => item.id)
  );
}
