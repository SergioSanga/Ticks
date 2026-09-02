import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { AvatarComponent } from '../../../workspace/components/avatar/avatar.component';
import { ChatMessage, MessageSegmentKind } from '../../models/chat-view.model';
import { parseMessageBody } from '../../utils/message-body.util';
import { formatFullTimestamp } from '../../utils/message.mapper';
import { MessageStore } from '../../store/message.store';

@Component({
  selector: 'app-message-item',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [AvatarComponent],
  templateUrl: './message-item.component.html',
  styleUrl: './message-item.component.scss',
  host: {
    class: 'message',
    '[class.message--self]': 'self()',
    '[class.message--grouped]': 'message().grouped',
    '[attr.data-message-id]': 'message().id',
  },
})
export class MessageItemComponent {
  readonly message = input.required<ChatMessage>();
  readonly self = input(false);
  readonly threadOpen = output<ChatMessage>();
  readonly authorClick = output<string>();
  readonly editRequested = output<{ messageId: string; content: string }>();

  protected readonly editing = signal(false);
  protected readonly draftText = signal('');

  private readonly messageStore = inject(MessageStore, { optional: true });

  protected readonly SegmentKind = MessageSegmentKind;
  protected readonly mentionMap = computed(() => {
    const store = this.messageStore;
    if (!store) {
      return undefined;
    }
    const members = store.workspaceMembers() as readonly { userId: string; username: string }[];
    return new Map(members.map(m => [m.userId, m.username]));
  });
  protected readonly segments = computed(() =>
    parseMessageBody(this.message().body, this.mentionMap())
  );
  protected readonly fullTimestamp = computed(() => {
    const createdAt = this.message().createdAt;
    return createdAt ? formatFullTimestamp(createdAt) : this.message().time;
  });
  protected readonly hasAuthorLink = computed(() => !!this.message().author.userId);

  protected onOpenThread(): void {
    this.threadOpen.emit(this.message());
  }

  protected onOpenAuthor(): void {
    const userId = this.message().author.userId;
    if (userId) {
      this.authorClick.emit(userId);
    }
  }

  protected onDraftInput(event: Event): void {
    this.draftText.set((event.target as HTMLTextAreaElement).value);
  }

  protected startEdit(): void {
    this.draftText.set(this.message().body);
    this.editing.set(true);
  }

  protected cancelEdit(): void {
    this.editing.set(false);
  }

  protected saveEdit(): void {
    const value = this.draftText().trim();
    if (!value) return;
    this.editRequested.emit({ messageId: this.message().id, content: value });
    this.editing.set(false);
  }
}
