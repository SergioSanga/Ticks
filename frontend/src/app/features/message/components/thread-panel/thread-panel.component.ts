import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  Injector,
  afterNextRender,
  effect,
  inject,
  input,
  output,
  viewChild,
} from '@angular/core';
import { ChatMessage } from '../../models/chat-view.model';
import {
  ComposerSubmit,
  MessageComposerComponent,
} from '../message-composer/message-composer.component';
import { MessageItemComponent } from '../message-item/message-item.component';

@Component({
  selector: 'app-thread-panel',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [MessageComposerComponent, MessageItemComponent],
  templateUrl: './thread-panel.component.html',
  styleUrl: './thread-panel.component.scss',
})
export class ThreadPanelComponent {
  private readonly injector = inject(Injector);
  private readonly messagesRef = viewChild<ElementRef<HTMLElement>>('messages');

  readonly rootMessage = input.required<ChatMessage>();
  readonly replies = input.required<ChatMessage[]>();
  readonly channelName = input.required<string>();
  readonly currentUserId = input<string>('');
  readonly isFollowing = input<boolean | null>(null);
  readonly isFollowLoading = input<boolean>(false);
  readonly highlightedReplyId = input<string | null>(null);
  readonly closed = output<void>();
  readonly replySent = output<ComposerSubmit>();
  readonly followToggled = output<void>();
  readonly editRequested = output<{ messageId: string; content: string }>();
  readonly deleteRequested = output<ChatMessage>();

  constructor() {
    effect(() => {
      const replies = this.replies();
      if (replies.length === 0) {
        return;
      }
      const highlightedReplyId = this.highlightedReplyId();
      afterNextRender(() => this.revealReply(highlightedReplyId), { injector: this.injector });
    });
  }

  private revealReply(replyId: string | null): void {
    if (!replyId) {
      this.scrollToBottom();
      return;
    }
    const replies =
      this.messagesRef()?.nativeElement.querySelectorAll<HTMLElement>('[data-reply-id]');
    const reply = Array.from(replies ?? []).find(element => element.dataset['replyId'] === replyId);
    reply?.scrollIntoView({ behavior: 'smooth', block: 'center' });
    reply?.focus({ preventScroll: true });
  }

  private scrollToBottom(): void {
    const el = this.messagesRef()?.nativeElement;
    if (el) {
      el.scrollTop = el.scrollHeight;
    }
  }
}
