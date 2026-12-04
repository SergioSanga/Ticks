import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { DatePipe } from '@angular/common';
import { AvatarComponent } from '../../../workspace/components/avatar/avatar.component';
import { AvatarColor } from '../../../workspace/models/chat-view.model';
import { UserStatus } from '../../../../models';

export interface MemberProfile {
  readonly userId: string;
  readonly name: string;
  readonly username: string;
  readonly roleName: string;
  readonly isActive: boolean;
  readonly createdAt: string;
  readonly initials: string;
  readonly color: AvatarColor;
}

@Component({
  selector: 'app-member-profile-panel',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [AvatarComponent, DatePipe],
  templateUrl: './member-profile-panel.component.html',
  styleUrl: './member-profile-panel.component.scss',
})
export class MemberProfilePanelComponent {
  readonly open = input(false);
  readonly member = input<MemberProfile | null>(null);
  readonly isSelf = input(false);
  readonly canPin = input(false);
  readonly isPinned = input(false);
  readonly isBlocked = input(false);
  readonly isBlockLoading = input(false);

  readonly closed = output<void>();
  readonly directMessageRequested = output<string>();
  readonly pinToggled = output<boolean>();
  readonly blockToggled = output<boolean>();

  protected readonly status = computed(() =>
    this.member()?.isActive ? UserStatus.ONLINE : UserStatus.OFFLINE
  );

  protected readonly statusLabel = computed(() =>
    this.member()?.isActive ? 'Activo' : 'Inactivo'
  );

  protected onClose(): void {
    this.closed.emit();
  }

  protected onStartDirectMessage(): void {
    const member = this.member();
    if (member && !this.isSelf()) {
      this.directMessageRequested.emit(member.userId);
    }
  }

  protected onPinToggled(event: Event): void {
    this.pinToggled.emit((event.target as HTMLInputElement).checked);
  }

  protected onBlockToggled(event: Event): void {
    this.blockToggled.emit((event.target as HTMLInputElement).checked);
  }
}
