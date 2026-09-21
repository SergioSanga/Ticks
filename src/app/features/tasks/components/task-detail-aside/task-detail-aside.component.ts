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
import { firstValueFrom } from 'rxjs';
import { AuthStore } from '../../../auth/store/auth.store';
import { Task } from '../../models/task.model';
import { TaskDatePipe } from '../../pipes/task-date.pipe';
import { TaskCodePipe } from '../../../../shared/pipes/task-code.pipe';
import { CapitalizePipe } from '../../../../shared/pipes/capitalize.pipe';
import { ChannelsService } from '../../../channels/services/channels.service';
import { WorkspaceStore } from '../../../workspace/store/workspace.store';
import { MessageStore } from '../../../message/store/message.store';
import { MessageService } from '../../../message/services/message.service';

@Component({
  selector: 'app-task-detail-aside',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [TaskDatePipe, TaskCodePipe, CapitalizePipe],
  templateUrl: './task-detail-aside.component.html',
  styleUrl: './task-detail-aside.component.scss',
})
export class TaskDetailAsideComponent {
  readonly open = input(false);
  readonly task = input<Task | null>(null);
  readonly showGoToMessage = input(true);
  private readonly authStore = inject(AuthStore);
  readonly canEdit = computed(() => {
    const task = this.task();
    const userId = this.authStore.user()?.id;
    return (
      !!userId && !!task && (task.createdBy === userId || task.assignees.some(a => a.id === userId))
    );
  });

  readonly closed = output<void>();
  readonly editRequested = output<Task>();
  readonly goToMessage = output<Task>();

  readonly workspaceName = computed(() => this.workspaceStore.selectedWorkspace()?.name ?? '');

  private readonly channelsService = inject(ChannelsService);
  private readonly workspaceStore = inject(WorkspaceStore);
  private readonly messageStore = inject(MessageStore);
  private readonly messageService = inject(MessageService);
  private readonly channels = signal<Map<string, string>>(new Map());
  readonly messageContent = signal<string | null>(null);
  readonly messageAuthorName = signal<string | null>(null);

  readonly channelName = computed(() => {
    const id = this.task()?.channelId;
    if (!id) return null;
    const fromMap = this.channels().get(id);
    if (fromMap) return fromMap;
    const direct = this.messageStore.directChannels().find(c => c.id === id);
    if (direct) return direct.name;
    const channel = this.messageStore.channels().find(c => c.id === id);
    if (channel) return channel.name;
    return null;
  });

  private detailSeq = 0;

  constructor() {
    effect(
      () => {
        if (!this.open()) return;
        const t = this.task();
        const wsId = t?.workspaceId ?? this.workspaceStore.selectedWorkspace()?.id;
        if (!wsId) return;
        const seq = ++this.detailSeq;
        if (this.channels().size === 0) {
          void firstValueFrom(this.channelsService.loadWithMembership(wsId)).then(list => {
            if (seq !== this.detailSeq) return;
            const map = new Map<string, string>();
            for (const ch of list) map.set(ch.id, ch.name);
            this.channels.set(map);
          });
        }
        if (t?.messageId && t?.channelId) {
          this.messageContent.set(null);
          this.messageAuthorName.set(null);
          void firstValueFrom(this.messageService.getMessages(wsId, t.channelId))
            .then(msgs => {
              if (seq !== this.detailSeq || this.task()?.id !== t.id) return;
              const found = msgs.find(m => m.id === t.messageId);
              this.messageContent.set(found?.content ?? null);
              if (found) {
                void firstValueFrom(this.channelsService.getWorkspaceMembers(wsId)).then(
                  members => {
                    if (seq !== this.detailSeq) return;
                    const author = members.find(m => m.userId === found.userId);
                    this.messageAuthorName.set(author ? `@${author.username}` : null);
                  }
                );
              }
            })
            .catch(() => {
              if (seq !== this.detailSeq) return;
              this.messageContent.set(null);
              this.messageAuthorName.set(null);
            });
        } else {
          this.messageContent.set(null);
          this.messageAuthorName.set(null);
        }
      },
      { allowSignalWrites: true }
    );
  }
}
