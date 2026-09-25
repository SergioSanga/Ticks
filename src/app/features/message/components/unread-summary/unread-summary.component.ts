import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { AiIconComponent } from '../../../../shared/components/ai-icon/ai-icon.component';
import { AiTextRevealComponent } from '../../../../shared/components/ai-text-reveal/ai-text-reveal.component';
import { UnreadSummary } from '../../models/message-dto.model';

@Component({
  selector: 'app-unread-summary',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [CommonModule, AiIconComponent, AiTextRevealComponent],
  templateUrl: './unread-summary.component.html',
  styleUrl: './unread-summary.component.scss',
})
export class UnreadSummaryComponent {
  readonly unreadCount = input<number>(0);
  readonly firstUnreadMessageId = input<string | null>(null);
  readonly summary = input<UnreadSummary | null>(null);
  readonly summarizedCount = input<number>(0);
  readonly isLoading = input<boolean>(false);
  readonly error = input<string | null>(null);

  readonly summarizeRequested = output<void>();
  readonly closed = output<void>();
  readonly goToFirstUnread = output<string>();
}
