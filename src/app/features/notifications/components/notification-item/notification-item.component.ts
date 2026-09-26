import { Component, inject, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  Notification,
  NotificationType,
  isSystemNotification,
} from '../../models/notification.model';
import { AvatarComponent } from '../../../workspace/components/avatar/avatar.component';
import { AvatarColor } from '../../../workspace/models/chat-view.model';
import { I18nService } from '../../../../core/services/i18n.service';

@Component({
  selector: 'app-notification-item',
  standalone: true,
  imports: [CommonModule, AvatarComponent],
  templateUrl: './notification-item.component.html',
  styleUrl: './notification-item.component.scss',
})
export class NotificationItemComponent {
  readonly NotificationType = NotificationType;

  readonly item = input.required<Notification>();
  readonly groupCount = input(1);
  readonly expanded = input(false);
  readonly compact = input(false);
  readonly view = output<Notification>();
  readonly toggled = output<void>();

  private readonly i18n = inject(I18nService);

  onActivate(): void {
    if (this.groupCount() > 1 && !this.expanded()) {
      this.toggled.emit();
    } else {
      this.view.emit(this.item());
    }
  }

  onToggleChevron(event: Event): void {
    event.stopPropagation();
    this.toggled.emit();
  }

  get isSystem(): boolean {
    return isSystemNotification(this.item());
  }

  get actorInitials(): string {
    return this.isSystem ? 'T' : this.item().user.initials;
  }

  get actorColor(): AvatarColor {
    return this.isSystem ? AvatarColor.Blurple : this.item().user.color;
  }

  get displayTitle(): string {
    const key = this.item().titleKey;
    if (!key) return this.item().title;
    const localized = this.i18n.translate(key);
    return localized !== key ? localized : this.item().title;
  }

  typeLabel(): string {
    const type = this.item().type;
    const labels: Record<NotificationType, string> = {
      [NotificationType.Pinned]: 'fijó un mensaje',
      [NotificationType.Mention]: 'te mencionó',
      [NotificationType.Reaction]: 'reaccionó a tu mensaje',
      [NotificationType.Reply]: 'respondió en',
      [NotificationType.Task]: '',
      [NotificationType.TaskUpdate]: 'actualizó',
      [NotificationType.Dm]: 'te envió un mensaje',
      [NotificationType.ChannelInvite]: 'te invitó a',
      [NotificationType.Profile]: 'actualizó tu perfil',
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
