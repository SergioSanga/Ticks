import {
  ChangeDetectionStrategy,
  Component,
  computed,
  ElementRef,
  HostListener,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { MessageReceipt } from '../../models/chat-view.model';
import { AvatarComponent } from '../../../workspace/components/avatar/avatar.component';
import { ReactionPickerComponent } from '../reaction-picker/reaction-picker.component';
import { REACTION_SECTIONS } from '../reaction-picker/reaction-picker.model';
import { ChatMessage, MessageAction, MessageSegmentKind } from '../../models/chat-view.model';
import { renderMessageBody } from '../../utils/message-format.util';
import { parseMessageBody } from '../../utils/message-body.util';
import { formatFullTimestamp } from '../../utils/message.mapper';
import { MessageStore } from '../../store/message.store';
import { TaskCodePipe } from '../../../../shared/pipes/task-code.pipe';
import { MessageAttachmentsComponent } from '../message-attachments/message-attachments.component';
import { LinkPreviewsComponent } from '../link-previews/link-previews.component';
import { MenuComponent, MenuItem } from '../../../../shared/components/menu';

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
    MenuComponent,
  ],
  templateUrl: './message-item.component.html',
  styleUrl: './message-item.component.scss',
  host: {
    class: 'message',
    '[class.message--self]': 'self()',
    '[class.message--grouped]': 'message().grouped',
    '[class.message--pending]': '!!message().sendState',
    '[attr.data-message-id]': 'message().id',
  },
})
export class MessageItemComponent {
  readonly message = input.required<ChatMessage>();
  readonly self = input(false);
  readonly inThread = input(false);
  readonly readTimes = input<readonly (string | null)[]>([]);
  readonly retrySend = output<string>();
  readonly discardFailed = output<string>();
  readonly threadOpen = output<ChatMessage>();
  readonly authorClick = output<string>();
  readonly editRequested = output<{ messageId: string; content: string }>();
  readonly deleteRequested = output<ChatMessage>();
  readonly reactionToggled = output<{ messageId: string; emoji: string }>();
  readonly createTask = output<ChatMessage>();
  readonly hasTask = input(false);
  readonly linkedTask = input<import('../../../tasks/models/task.model').Task | null>(null);
  readonly openTask = output<import('../../../tasks/models/task.model').Task>();

  protected readonly editing = signal(false);
  protected readonly draftText = signal('');
  protected readonly showPicker = signal(false);
  protected readonly menuOpen = signal(false);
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
  protected readonly readersCount = computed(() => {
    const createdAt = this.message().createdAt;
    if (!createdAt) return 0;
    const sentAt = new Date(createdAt).getTime();
    return this.readTimes().filter(time => !!time && new Date(time).getTime() >= sentAt).length;
  });

  protected readonly receipt = computed<MessageReceipt | null>(() => {
    if (!this.self()) return null;
    const sendState = this.message().sendState;
    if (sendState) return sendState;
    const total = this.readTimes().length;
    return total > 0 && this.readersCount() === total ? 'read' : 'sent';
  });

  protected readonly receiptLabel = computed(() => {
    const total = this.readTimes().length;
    switch (this.receipt()) {
      case 'sending':
        return 'Enviando…';
      case 'failed':
        return 'No se envió';
      case 'read':
        return total > 1 ? 'Leído por todos' : 'Leído';
      case 'sent':
        return total > 1 ? `Enviado · leído por ${this.readersCount()} de ${total}` : 'Enviado';
      default:
        return '';
    }
  });

  protected readonly fullTimestamp = computed(() => {
    const createdAt = this.message().createdAt;
    return createdAt ? formatFullTimestamp(createdAt) : this.message().time;
  });
  protected readonly hasAuthorLink = computed(() => !!this.message().author.userId);

  protected readonly menuItems = computed<MenuItem[]>(() => {
    const items: MenuItem[] = [];
    if (this.canManagePins()) {
      items.push({
        id: MessageAction.Pin,
        label: this.message().pinned ? 'Desfijar mensaje' : 'Fijar mensaje',
        icon: 'pin',
      });
    }
    items.push({ id: MessageAction.React, label: 'Añadir reacción', icon: 'plus' });
    if (!this.isOwnThreadOpen() && !this.inThread()) {
      items.push({ id: MessageAction.Thread, label: 'Responder en hilo', icon: 'dm' });
    }
    if (this.self()) {
      items.push({ id: MessageAction.Edit, label: 'Editar mensaje', icon: 'edit' });
    }
    items.push({ id: MessageAction.Task, label: 'Crear tarea', icon: 'tasks' });
    if (this.self()) {
      items.push({
        id: MessageAction.Delete,
        label: 'Eliminar mensaje',
        icon: 'trash',
        tone: 'danger',
      });
    }
    return items;
  });

  private readonly pickerRef = viewChild<ElementRef<HTMLElement>>('picker');
  private readonly attachmentsView = viewChild(MessageAttachmentsComponent);

  protected readonly deletedNote = computed(() => {
    const total = this.message().attachments?.length ?? 0;
    if (total === 0 || this.message().body.trim()) return '';
    const view = this.attachmentsView();
    if (!view || view.visible().length > 0) return '';
    return total === 1 ? 'Archivo eliminado' : 'Archivos eliminados';
  });

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    if (!this.showPicker()) return;
    const picker = this.pickerRef()?.nativeElement;
    if (picker && !picker.contains(event.target as Node)) {
      this.showPicker.set(false);
    }
  }

  @HostListener('document:keydown.escape')
  onEscape(): void {
    this.showPicker.set(false);
  }

  protected onMenuAction(action: string): void {
    switch (action as MessageAction) {
      case MessageAction.Pin:
        if (!this.pinBusy()) {
          this.togglePin();
        }
        return;
      case MessageAction.React:
        this.showPicker.set(true);
        return;
      case MessageAction.Thread:
        this.onOpenThread();
        return;
      case MessageAction.Edit:
        this.startEdit();
        return;
      case MessageAction.Task:
        this.createTask.emit(this.message());
        return;
      case MessageAction.Delete:
        this.deleteRequested.emit(this.message());
        return;
    }
  }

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
