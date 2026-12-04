import { ChangeDetectionStrategy, Component, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { AiIconComponent } from '../../../../shared/components/ai-icon/ai-icon.component';
import { AiTextRevealComponent } from '../../../../shared/components/ai-text-reveal/ai-text-reveal.component';
import { SummaryMode, UnreadSummary } from '../../models/message-dto.model';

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

  readonly conversationOpen = input<boolean>(false);

  readonly summarizeRequested = output<SummaryMode>();
  readonly conversationSummaryRequested = output<SummaryMode>();
  protected readonly mode = signal<SummaryMode>('BASIC');
  protected readonly source = signal<'unread' | 'conversation'>('unread');

  protected request(mode: SummaryMode): void {
    this.mode.set(mode);
    this.source.set('unread');
    this.summarizeRequested.emit(mode);
  }

  protected requestConversation(mode: SummaryMode): void {
    this.mode.set(mode);
    this.source.set('conversation');
    this.conversationSummaryRequested.emit(mode);
  }

  protected retryBasic(): void {
    if (this.source() === 'conversation') {
      this.requestConversation('BASIC');
    } else {
      this.request('BASIC');
    }
  }
  readonly closed = output<void>();
  readonly goToFirstUnread = output<string>();
}
