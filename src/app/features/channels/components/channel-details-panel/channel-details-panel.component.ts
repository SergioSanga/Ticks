import {
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { catchError, map, of, startWith, switchMap } from 'rxjs';
import { DatePipe } from '@angular/common';
import {
  Channel,
  ChannelDetailsTab,
  ChannelDetailsTabItem,
  ChannelFilesState,
  ChannelMemberDetail,
} from '../../models/channel.model';
import { MessageService } from '../../../message/services/message.service';
import { MessageAttachmentsComponent } from '../../../message/components/message-attachments/message-attachments.component';
import { ChatAttachment } from '../../../message/models/chat-view.model';
import { ConversationFileDto } from '../../../message/models/message-dto.model';
import { FileUtils } from '../../../../utils';

const FILES_ERROR = 'No se pudieron cargar los archivos.';
const IDLE_FILES: ChannelFilesState = { loading: false, error: null, files: [] };
const LOADING_FILES: ChannelFilesState = { loading: true, error: null, files: [] };
const FAILED_FILES: ChannelFilesState = { loading: false, error: FILES_ERROR, files: [] };

@Component({
  selector: 'app-channel-details-panel',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DatePipe, MessageAttachmentsComponent],
  templateUrl: './channel-details-panel.component.html',
  styleUrl: './channel-details-panel.component.scss',
})
export class ChannelDetailsPanelComponent {
  readonly open = input(false);
  readonly channel = input<Channel | null>(null);
  readonly members = input<readonly ChannelMemberDetail[]>([]);
  readonly isLoading = input(false);
  readonly isMember = input(true);
  readonly currentUserId = input<string>('');
  readonly workspaceName = input('');

  readonly closed = output<void>();
  readonly leaveRequested = output<void>();
  readonly deleteRequested = output<void>();
  readonly addMemberRequested = output<void>();

  readonly Tab = ChannelDetailsTab;
  readonly activeTab = signal<ChannelDetailsTab>(ChannelDetailsTab.About);
  readonly tab = input<ChannelDetailsTab>(ChannelDetailsTab.About);
  readonly memberSearchQuery = signal('');

  readonly tabs: readonly ChannelDetailsTabItem[] = [
    { id: ChannelDetailsTab.About, label: 'Acerca de' },
    { id: ChannelDetailsTab.Members, label: 'Miembros' },
    { id: ChannelDetailsTab.Files, label: 'Archivos' },
    { id: ChannelDetailsTab.Media, label: 'Media' },
  ];

  private readonly tabSync = effect(
    () => {
      if (this.open()) {
        this.activeTab.set(this.tab());
      }
    },
    { allowSignalWrites: true }
  );

  readonly filteredMembers = computed(() => {
    const query = this.memberSearchQuery().toLowerCase();
    const all = this.members();
    if (!query) return all;
    return all.filter(
      m => m.name.toLowerCase().includes(query) || m.username.toLowerCase().includes(query)
    );
  });

  readonly adminMembers = computed(() =>
    this.filteredMembers().filter(m => m.role === 'OWNER' || m.role === 'ADMIN')
  );

  readonly regularMembers = computed(() =>
    this.filteredMembers().filter(m => m.role !== 'OWNER' && m.role !== 'ADMIN')
  );

  readonly memberTabLabel = computed(() => `Miembros ${this.members().length}`);

  readonly creatorName = computed(() => {
    const channel = this.channel();
    if (!channel) return '';
    const creator = this.members().find(m => m.userId === channel.createdBy);
    return creator?.name ?? '';
  });

  readonly isOwner = computed(() => {
    const channel = this.channel();
    if (!channel) return false;
    const me = this.members().find(m => m.userId === this.currentUserId());
    return me?.role === 'OWNER' || me?.role === 'ADMIN';
  });

  private readonly messageService = inject(MessageService);
  private readonly retryTick = signal(0);

  private readonly filesRequest = computed(() => ({
    channelId: this.open() ? (this.channel()?.id ?? null) : null,
    tick: this.retryTick(),
  }));

  private readonly filesState = toSignal(
    toObservable(this.filesRequest).pipe(
      switchMap(({ channelId }) => {
        if (!channelId) {
          return of(IDLE_FILES);
        }
        return this.messageService.getConversationFiles(channelId).pipe(
          map(files => ({ loading: false, error: null, files }) as ChannelFilesState),
          catchError(() => of(FAILED_FILES)),
          startWith(LOADING_FILES)
        );
      })
    ),
    { initialValue: IDLE_FILES }
  );

  readonly filesLoading = computed(() => this.filesState().loading);
  readonly filesError = computed(() => this.filesState().error);

  readonly documents = computed(() => this.toAttachments(f => !FileUtils.isMedia(f.mimeType)));
  readonly mediaFiles = computed(() => this.toAttachments(f => FileUtils.isMedia(f.mimeType)));

  private toAttachments(predicate: (file: ConversationFileDto) => boolean): ChatAttachment[] {
    return this.filesState()
      .files.filter(predicate)
      .map(file => ({
        fileItemId: file.fileItemId,
        fileName: file.fileName,
        mimeType: file.mimeType,
        fileSize: file.fileSize,
        isImage: FileUtils.isImage(file.mimeType),
      }));
  }

  labelFor(tab: ChannelDetailsTabItem): string {
    if (tab.id === ChannelDetailsTab.Members) {
      return this.memberTabLabel();
    }
    if (this.filesLoading() || this.filesError()) {
      return tab.label;
    }
    if (tab.id === ChannelDetailsTab.Files) {
      return `${tab.label} ${this.documents().length}`;
    }
    if (tab.id === ChannelDetailsTab.Media) {
      return `${tab.label} ${this.mediaFiles().length}`;
    }
    return tab.label;
  }

  setTab(tab: ChannelDetailsTab): void {
    this.activeTab.set(tab);
  }

  retryFiles(): void {
    this.retryTick.update(tick => tick + 1);
  }

  onMemberSearch(event: Event): void {
    this.memberSearchQuery.set((event.target as HTMLInputElement).value);
  }

  onClose(): void {
    this.closed.emit();
  }

  onLeave(): void {
    this.leaveRequested.emit();
  }

  onDelete(): void {
    this.deleteRequested.emit();
  }

  onAddMember(): void {
    this.addMemberRequested.emit();
  }

  getRoleLabel(role: string): string {
    switch (role) {
      case 'OWNER':
        return 'Propietario';
      case 'ADMIN':
        return 'Admin';
      default:
        return 'Miembro';
    }
  }

  getStatusLabel(member: ChannelMemberDetail): string {
    if (member.isActive) return 'Activo';
    return 'Inactivo';
  }
}
