import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { UserStatus } from '../../../../models';
import { AvatarColor } from '../../models/chat-view.model';

@Component({
  selector: 'app-avatar',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './avatar.component.html',
  styleUrl: './avatar.component.scss',
  host: {
    class: 'avatar',
    '[style.--avatar-size.px]': 'size()',
    '[style.--avatar-radius.px]': 'radius()',
  },
})
export class AvatarComponent {
  readonly initials = input.required<string>();
  readonly color = input<AvatarColor>(AvatarColor.Blurple);
  readonly status = input<UserStatus | null>(null);
  readonly size = input(36);

  readonly radius = computed(() => Math.round(this.size() * 0.3));
  readonly colorClass = computed(() => `avatar__fill--${this.color()}`);
  readonly statusClass = computed(() => `avatar__status--${this.status()}`);
}
