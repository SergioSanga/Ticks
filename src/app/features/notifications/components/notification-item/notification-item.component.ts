import { Component, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Notification, NotificationType } from '../../models/notification.model';

@Component({
  selector: 'app-notification-item',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="notifications__item" [class.notifications__item--unread]="!item().read">
      <div class="notifications__item-avatar">
        {{ item().user.initials }}
      </div>
      <div class="notifications__item-content">
        <div class="notifications__item-header">
          <span class="notifications__item-name">{{ item().user.name }}</span>
          <span class="notifications__item-type">{{ typeLabel() }}</span>
          @if (item().channel) {
            <span class="notifications__item-channel">#{{ item().channel }}</span>
          }
        </div>
        <div class="notifications__item-body">
          @if (item().preview) {
            <span class="notifications__item-preview">{{ item().preview }}</span>
          }
          @if (item().task) {
            <span class="notifications__item-task">{{ item().task }}</span>
          }
          @if (item().emoji && item().message) {
            <span class="notifications__item-emoji">{{ item().emoji }}</span>
            <span class="notifications__item-message">{{ item().message }}</span>
          }
        </div>
        <div class="notifications__item-meta">
          <span class="notifications__item-time">{{ relativeTime() }}</span>
          @if (!item().read) {
            <span class="notifications__item-dot"></span>
          }
        </div>
      </div>
      <div class="notifications__item-actions">
        <button type="button" class="notifications__action-btn" aria-label="Ver">
          <i class="syn-icon-arrow-right" aria-hidden="true"></i>
        </button>
        <button
          type="button"
          class="notifications__action-btn"
          aria-label="Marcar como leído"
          (click)="markRead.emit(item().id)"
        >
          <i class="syn-icon-check" aria-hidden="true"></i>
        </button>
      </div>
    </div>
  `,
  styleUrl: './notification-item.component.scss',
})
export class NotificationItemComponent {
  readonly item = input.required<Notification>();
  readonly markRead = output<string>();

  typeLabel(): string {
    const type = this.item().type;
    const labels: Record<NotificationType, string> = {
      [NotificationType.Mention]: 'te mencionó',
      [NotificationType.Reaction]: 'reaccionó a tu mensaje',
      [NotificationType.Reply]: 'respondió en',
      [NotificationType.Task]: '',
      [NotificationType.TaskUpdate]: 'actualizó',
      [NotificationType.Dm]: 'te envió un mensaje',
      [NotificationType.ChannelInvite]: 'te invitó a',
    };
    return labels[type] ?? '';
  }

  relativeTime(): string {
    const created = new Date(this.item().createdAt);
    const now = new Date();
    const diffMs = now.getTime() - created.getTime();
    const diffMin = Math.floor(diffMs / 60000);
    if (diffMin < 1) return 'Ahora';
    if (diffMin < 60) return `Hace ${diffMin} min`;
    const diffH = Math.floor(diffMs / 3600000);
    if (diffH < 24) return `Hace ${diffH} h`;
    const diffD = Math.floor(diffMs / 86400000);
    if (diffD < 7) return `Hace ${diffD} d`;
    return created.toLocaleDateString('es-ES', { day: 'numeric', month: 'short' });
  }
}
