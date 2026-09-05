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
  readonly closed = output<void>();
  readonly replySent = output<ComposerSubmit>();
  readonly followToggled = output<void>();
  readonly editRequested = output<{ messageId: string; content: string }>();

  constructor() {
    effect(() => {
      if (this.replies().length === 0) {
        return;
      }
      afterNextRender(() => this.scrollToBottom(), { injector: this.injector });
    });
  }

  private scrollToBottom(): void {
    const el = this.messagesRef()?.nativeElement;
    if (el) {
      el.scrollTop = el.scrollHeight;
    }
  }
}
