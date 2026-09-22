import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  HostListener,
  computed,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ToolbarComponent, ToolbarCommand } from '../../../../shared/components/toolbar';
import { MentionSuggestionsComponent } from '../mention-suggestions/mention-suggestions.component';
import { ComposerAttachmentsComponent } from '../composer-attachments/composer-attachments.component';
import { MessageStore } from '../../store/message.store';
import { WorkspaceMemberDto } from '../../models/message-dto.model';
import { PendingAttachment } from '../../../../models';
import { FileService, toUploadErrorMessage } from '../../../files/services/file.service';
import { WorkspaceStore } from '../../../workspace/store/workspace.store';
import { I18nService } from '../../../../core/services/i18n.service';
import {
  FileUtils,
  MAX_ATTACHMENTS_PER_MESSAGE,
  MAX_ATTACHMENT_BYTES,
  TextUtils,
} from '../../../../utils';

export interface ComposerSubmit {
  readonly content: string;
  readonly fileItemIds: readonly string[];
}

@Component({
  selector: 'app-message-composer',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ToolbarComponent, MentionSuggestionsComponent, ComposerAttachmentsComponent],
  templateUrl: './message-composer.component.html',
  styleUrl: './message-composer.component.scss',
  host: { class: 'composer' },
})
export class MessageComposerComponent {
  private readonly messageStore = inject(MessageStore);
  private readonly workspaceStore = inject(WorkspaceStore);
  private readonly fileService = inject(FileService);
  private readonly i18n = inject(I18nService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly editorRef = viewChild<ElementRef<HTMLElement>>('editor');
  private readonly fileInputRef = viewChild<ElementRef<HTMLInputElement>>('fileInput');
  private readonly sourceFiles = new Map<string, File>();

  readonly channelName = input.required<string>();
  readonly typingNames = input<string[]>([]);
  readonly compact = input(false);
  readonly send = output<ComposerSubmit>();
  readonly typing = output<void>();

  protected readonly typingNamesText = computed(() => {
    const names = this.typingNames();
    const last = names[names.length - 1];
    if (names.length <= 1) {
      return last ?? '';
    }
    const list = names.slice(0, -1).join(', ');
    return this.i18n.currentLanguage() === 'es' ? `${list} y ${last}` : `${list} and ${last}`;
  });

  protected readonly typingVerb = computed(() =>
    this.i18n.translate(this.typingNames().length > 1 ? 'chat.typing.many' : 'chat.typing.one')
  );

  protected readonly placeholder = computed(() =>
    this.compact() ? 'Responder en el hilo' : `Mensaje a #${this.channelName()}`
  );

  protected readonly attachments = signal<readonly PendingAttachment[]>([]);
  protected readonly attachmentError = signal<string | null>(null);

  protected readonly hasPendingUploads = computed(() =>
    this.attachments().some(a => a.fileItemId === null && a.error === null)
  );

  protected readonly canSubmit = computed(
    () =>
      !this.hasPendingUploads() &&
      (this.hasContent() || this.attachments().some(a => a.fileItemId !== null))
  );

  protected readonly mentionQuery = signal<string | null>(null);
  protected readonly mentionStart = signal<number | null>(null);
  protected readonly activeIndex = signal(0);

  protected readonly formatCommands: (ToolbarCommand | '|')[] = [
    { id: 'bold', glyph: 'B', style: 'bold', label: 'Negrita' },
    { id: 'italic', glyph: 'I', style: 'italic', label: 'Cursiva' },
    { id: 'strike', glyph: 'S', style: 'strike', label: 'Tachado' },
    { id: 'code', glyph: '</>', style: 'code', label: 'Código' },
    { id: 'quote', glyph: '❝', label: 'Cita' },
    { id: 'list', glyph: '≡', label: 'Lista' },
    { id: 'ordered-list', glyph: '1.', style: 'code', label: 'Lista numerada' },
  ];

  protected readonly members = computed<readonly WorkspaceMemberDto[]>(
    () => this.messageStore.workspaceMembers() as readonly WorkspaceMemberDto[]
  );

  protected readonly filteredMembers = computed<readonly WorkspaceMemberDto[]>(() => {
    const query = this.mentionQuery();
    if (query === null) {
      return [];
    }
    const lowered = query.toLowerCase();
    return this.members()
      .filter(
        m => m.username.toLowerCase().includes(lowered) || m.name.toLowerCase().includes(lowered)
      )
      .slice(0, 5);
  });

  protected readonly showSuggestions = computed(
    () => this.mentionQuery() !== null && this.filteredMembers().length > 0
  );

  protected readonly hasContent = signal(false);

  private getPlainText(): string {
    return this.editorRef()?.nativeElement?.textContent ?? '';
  }

  protected onEditorInput(): void {
    this.hasContent.set(this.getPlainText().trim().length > 0);
    this.updateMentionState();
    this.typing.emit();
  }

  @HostListener('paste', ['$event'])
  protected onPaste(event: ClipboardEvent): void {
    event.preventDefault();
    const text = event.clipboardData?.getData('text/plain') ?? '';
    document.execCommand('insertText', false, text);
  }

  protected onKeydown(event: KeyboardEvent): void {
    if (event.key === 'Escape') {
      if (this.showSuggestions()) {
        event.preventDefault();
        this.clearMention();
      }
      return;
    }
    if (event.key === 'Enter') {
      event.preventDefault();
      if (this.showSuggestions()) {
        const member = this.filteredMembers()[this.activeIndex()];
        if (member) {
          this.selectMember(member);
        }
      } else {
        this.submit();
      }
      return;
    }
    if (!this.showSuggestions()) {
      return;
    }
    if (event.key === 'ArrowDown') {
      event.preventDefault();
      const next = (this.activeIndex() + 1) % this.filteredMembers().length;
      this.activeIndex.set(next);
      return;
    }
    if (event.key === 'ArrowUp') {
      event.preventDefault();
      const prev =
        (this.activeIndex() - 1 + this.filteredMembers().length) % this.filteredMembers().length;
      this.activeIndex.set(prev);
      return;
    }
    if (event.key === 'Tab') {
      const member = this.filteredMembers()[this.activeIndex()];
      if (member) {
        event.preventDefault();
        this.selectMember(member);
      }
    }
  }

  protected selectMember(member: WorkspaceMemberDto): void {
    const el = this.editorRef()?.nativeElement;
    if (!el) return;
    const selection = window.getSelection();
    if (!selection || selection.rangeCount === 0) return;

    const range = selection.getRangeAt(0);
    const textNode = range.startContainer;
    if (textNode.nodeType !== Node.TEXT_NODE) return;

    const caret = range.startOffset;
    const start = this.mentionStart();
    if (start === null || start < 0) return;

    const span = document.createElement('span');
    span.className = 'syn-link syn-link--mention';
    span.contentEditable = 'false';
    span.textContent = `@${member.username}`;

    const mentionRange = document.createRange();
    mentionRange.setStart(textNode, start);
    mentionRange.setEnd(textNode, caret);
    mentionRange.deleteContents();
    mentionRange.insertNode(span);

    const space = document.createTextNode('\u00A0');
    span.after(space);
    range.setStartAfter(space);
    range.collapse(true);
    selection.removeAllRanges();
    selection.addRange(range);

    this.clearMention();
  }

  protected openFilePicker(): void {
    this.fileInputRef()?.nativeElement.click();
  }

  protected onFilesSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const picked = Array.from(input.files ?? []);
    input.value = '';
    if (picked.length) {
      this.enqueue(picked);
    }
  }

  @HostListener('drop', ['$event'])
  protected onDrop(event: DragEvent): void {
    const dropped = Array.from(event.dataTransfer?.files ?? []);
    if (!dropped.length) {
      return;
    }
    event.preventDefault();
    this.enqueue(dropped);
  }

  @HostListener('dragover', ['$event'])
  protected onDragOver(event: DragEvent): void {
    if (event.dataTransfer?.types.includes('Files')) {
      event.preventDefault();
    }
  }

  protected removeAttachment(localId: string): void {
    const target = this.attachments().find(a => a.localId === localId);
    if (target?.previewUrl) {
      URL.revokeObjectURL(target.previewUrl);
    }
    if (target?.fileItemId) {
      this.fileService
        .delete(target.fileItemId)
        .pipe(takeUntilDestroyed(this.destroyRef))
        .subscribe({ error: () => undefined });
    }
    this.sourceFiles.delete(localId);
    this.attachments.update(list => list.filter(a => a.localId !== localId));
    this.attachmentError.set(null);
  }

  protected retryAttachment(localId: string): void {
    const file = this.sourceFiles.get(localId);
    if (!file) {
      return;
    }
    this.patchAttachment(localId, { percent: 0, error: null });
    this.startUpload(localId, file);
  }

  private enqueue(files: readonly File[]): void {
    const workspaceId = this.workspaceStore.selectedWorkspace()?.id;
    if (!workspaceId) {
      this.attachmentError.set('Seleccioná un workspace antes de adjuntar archivos.');
      return;
    }

    const room = MAX_ATTACHMENTS_PER_MESSAGE - this.attachments().length;
    if (room <= 0) {
      this.attachmentError.set(`Máximo ${MAX_ATTACHMENTS_PER_MESSAGE} archivos por mensaje.`);
      return;
    }

    const accepted = files.slice(0, room).filter(file => {
      if (file.size > MAX_ATTACHMENT_BYTES) {
        this.attachmentError.set(
          `${file.name} supera el límite de ${FileUtils.formatSize(MAX_ATTACHMENT_BYTES)}.`
        );
        return false;
      }
      return true;
    });

    if (files.length > room) {
      this.attachmentError.set(`Máximo ${MAX_ATTACHMENTS_PER_MESSAGE} archivos por mensaje.`);
    } else if (accepted.length === files.length) {
      this.attachmentError.set(null);
    }

    for (const file of accepted) {
      const localId = FileUtils.localId();
      this.sourceFiles.set(localId, file);
      this.attachments.update(list => [
        ...list,
        {
          localId,
          name: file.name,
          size: file.size,
          mimeType: file.type,
          percent: 0,
          fileItemId: null,
          error: null,
          previewUrl: FileUtils.isImage(file.type) ? URL.createObjectURL(file) : null,
        },
      ]);
      this.startUpload(localId, file);
    }
  }

  private startUpload(localId: string, file: File): void {
    const workspaceId = this.workspaceStore.selectedWorkspace()?.id;
    if (!workspaceId) {
      return;
    }
    this.fileService
      .upload(workspaceId, file)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: progress =>
          this.patchAttachment(localId, {
            percent: progress.percent,
            fileItemId: progress.item?.id ?? null,
          }),
        error: (error: unknown) =>
          this.patchAttachment(localId, { error: toUploadErrorMessage(error) }),
      });
  }

  private patchAttachment(localId: string, patch: Partial<PendingAttachment>): void {
    this.attachments.update(list =>
      list.map(a => (a.localId === localId ? { ...a, ...patch } : a))
    );
  }

  private clearAttachments(): void {
    for (const attachment of this.attachments()) {
      if (attachment.previewUrl) {
        URL.revokeObjectURL(attachment.previewUrl);
      }
    }
    this.sourceFiles.clear();
    this.attachments.set([]);
    this.attachmentError.set(null);
  }

  protected submit(): void {
    if (!this.canSubmit()) {
      return;
    }
    const value = this.getPlainText()
      .replace(/\u00A0/g, ' ')
      .trim();
    const fileItemIds = this.attachments()
      .map(a => a.fileItemId)
      .filter((id): id is string => id !== null);

    if (!value && !fileItemIds.length) {
      return;
    }

    this.send.emit({ content: value, fileItemIds });
    this.clearEditor();
    this.clearAttachments();
    this.clearMention();
    this.hasContent.set(false);
  }

  private clearEditor(): void {
    const el = this.editorRef()?.nativeElement;
    if (el) {
      el.textContent = '';
    }
  }

  private updateMentionState(): void {
    const selection = window.getSelection();
    if (!selection || selection.rangeCount === 0) return;

    const range = selection.getRangeAt(0);
    const textNode = range.startContainer;
    if (textNode.nodeType !== Node.TEXT_NODE) return;

    const text = textNode.textContent ?? '';
    const caret = range.startOffset;
    const result = TextUtils.getMentionQueryAtCaret(text, caret);
    if (result) {
      this.mentionQuery.set(result.query);
      this.mentionStart.set(result.start);
      this.activeIndex.set(0);
    } else {
      this.clearMention();
    }
  }

  protected clearMention(): void {
    this.mentionQuery.set(null);
    this.mentionStart.set(null);
    this.activeIndex.set(0);
  }
}
