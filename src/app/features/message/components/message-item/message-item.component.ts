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
import { ReactionPickerComponent } from '../reaction-picker/reaction-picker.component';
import { REACTION_SECTIONS } from '../reaction-picker/reaction-picker.model';
import { ChatMessage, MessageSegmentKind } from '../../models/chat-view.model';
import { renderMessageBody } from '../../utils/message-format.util';
import { parseMessageBody } from '../../utils/message-body.util';
import { formatFullTimestamp } from '../../utils/message.mapper';
import { MessageStore } from '../../store/message.store';
import { TaskCodePipe } from '../../../../shared/pipes/task-code.pipe';
import { MessageAttachmentsComponent } from '../message-attachments/message-attachments.component';
import { LinkPreviewsComponent } from '../link-previews/link-previews.component';

@Component({
  selector: 'app-message-item',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    AvatarComponent,
    ReactionPickerComponent,
    MessageAttachmentsComponent,
    TaskCodePipe,
    LinkPreviewsComponent,
  ],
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
  readonly inThread = input(false);
  readonly threadOpen = output<ChatMessage>();
  readonly authorClick = output<string>();
  readonly editRequested = output<{ messageId: string; content: string }>();
  readonly reactionToggled = output<{ messageId: string; emoji: string }>();
  readonly createTask = output<ChatMessage>();
  readonly hasTask = input(false);
  readonly linkedTask = input<import('../../../tasks/models/task.model').Task | null>(null);
  readonly openTask = output<import('../../../tasks/models/task.model').Task>();

  protected readonly editing = signal(false);
  protected readonly draftText = signal('');
  protected readonly showPicker = signal(false);
  protected readonly reactionSections = REACTION_SECTIONS;

  private readonly messageStore = inject(MessageStore, { optional: true });
  protected readonly canManagePins = computed(() => this.messageStore?.canManagePins() ?? false);
  protected readonly pinBusy = computed(() => !!this.messageStore?.pinActionId());

  protected togglePin(): void {
    void this.messageStore?.setMessagePinned(this.message().id, !this.message().pinned);
  }

  protected readonly isOwnThreadOpen = computed(() => {
    const store = this.messageStore;
    return store ? store.threadRoot()?.id === this.message().id : false;
  });

  protected readonly formattedBody = computed(() => renderMessageBody(this.message().body));
  protected readonly segments = computed(() => parseMessageBody(this.message().body));
  protected readonly hasLinks = computed(() =>
    this.segments().some(segment => segment.kind === MessageSegmentKind.Link)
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

  protected togglePicker(event: Event): void {
    event.preventDefault();
    event.stopImmediatePropagation();
    this.showPicker.update(v => !v);
  }

  protected onToggleReaction(emoji: string, event: Event): void {
    event.preventDefault();
    event.stopImmediatePropagation();
    this.toggleReaction(emoji);
  }

  private toggleReaction(emoji: string): void {
    this.reactionToggled.emit({ messageId: this.message().id, emoji });
    if (this.messageStore) {
      void this.messageStore.toggleReaction(this.message().id, emoji);
    }
  }

  protected onPick(emoji: string): void {
    this.showPicker.set(false);
    this.toggleReaction(emoji);
  }
}
