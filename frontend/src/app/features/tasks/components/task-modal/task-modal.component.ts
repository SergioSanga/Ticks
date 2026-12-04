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
import { FormsModule } from '@angular/forms';
import type { Task, TaskAssignee, TaskPriority, TaskStatus } from '../../models/task.model';
import {
  TasksService,
  type CreateTaskDto,
  type UpdateTaskDto,
  type WorkspaceMemberDto,
} from '../../services/tasks.service';
import { WorkspaceStore } from '../../../workspace/store/workspace.store';
import { ChannelsService } from '../../../channels/services/channels.service';
import type { Channel } from '../../../channels/models/channel.model';
import { TextUtils } from '../../../../utils';

@Component({
  selector: 'app-task-modal',
  standalone: true,
  imports: [FormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './task-modal.component.html',
  styleUrl: './task-modal.component.scss',
})
export class TaskModalComponent {
  readonly open = input(false);
  readonly mode = input<'create' | 'edit'>('create');
  readonly task = input<Task | null>(null);
  readonly initialChannelId = input<string | null>(null);
  readonly initialMessageId = input<string | null>(null);
  readonly initialDescription = input<string | null>(null);
  readonly initialChannelName = input<string | null>(null);

  readonly closed = output<void>();
  readonly confirmed = output<CreateTaskDto | UpdateTaskDto>();

  readonly title = computed(() => (this.mode() === 'edit' ? 'Editar tarea' : 'Nueva tarea'));
  readonly submitLabel = computed(() =>
    this.mode() === 'edit' ? 'Guardar cambios' : 'Crear tarea'
  );
  readonly isFromMessage = computed(() => !!this.initialMessageId() && !!this.initialChannelId());

  readonly codeValue = signal('');
  readonly titleValue = signal('');
  readonly descriptionValue = signal('');
  readonly statusValue = signal<TaskStatus>('todo');
  readonly priorityValue = signal<TaskPriority>('medium');
  readonly dueDateValue = signal('');
  readonly channelValue = signal('');
  readonly assigneeQuery = signal('');
  readonly assigneeOptions = signal<readonly WorkspaceMemberDto[]>([]);
  readonly selectedAssignees = signal<readonly TaskAssignee[]>([]);

  readonly availableChannels = signal<readonly Channel[]>([]);

  readonly codeTouched = signal(false);
  readonly titleTouched = signal(false);
  readonly descriptionTouched = signal(false);

  readonly codeError = computed(() => {
    const c = this.codeValue().trim();
    if (!c) return 'Codigo requerido';
    if (c.length < 3 || c.length > 20) return 'Codigo 3-20 caracteres';
    return null;
  });

  readonly titleError = computed(() => {
    const t = this.titleValue().trim();
    if (!t) return 'Titulo requerido';
    if (t.length > 100) return 'Max 100 caracteres';
    return null;
  });

  readonly descriptionError = computed(() => {
    const d = this.descriptionValue().trim();
    if (!d) return null;
    if (d.length > 500)
      return 'Caracteres permitidos superados, considere bajar a un maximo de 500';
    return null;
  });

  readonly isFormInvalid = computed(
    () => !!this.codeError() || !!this.titleError() || !!this.descriptionError()
  );

  private readonly tasksService = inject(TasksService);
  private readonly workspaceStore = inject(WorkspaceStore);
  private readonly channelsService = inject(ChannelsService);
  private searchSeq = 0;
  private channelsSeq = 0;

  constructor() {
    effect(
      () => {
        const isOpen = this.open();
        const t = this.task();
        const ch = this.initialChannelId();
        const mode = this.mode();
        const preDescription = this.initialDescription();
        if (!isOpen) return;
        const seq = ++this.channelsSeq;
        if (t && mode === 'edit') {
          this.codeValue.set(t.code);
          this.titleValue.set(t.title);
          this.descriptionValue.set(t.description ?? '');
          this.statusValue.set(t.status);
          this.priorityValue.set(t.priority);
          this.dueDateValue.set(t.dueDate ?? '');
          this.channelValue.set(t.channelId ?? ch ?? '');
          this.selectedAssignees.set([...t.assignees]);
        } else {
          this.codeValue.set('');
          this.titleValue.set('');
          this.descriptionValue.set(preDescription ?? '');
          this.statusValue.set('todo');
          this.priorityValue.set('medium');
          this.dueDateValue.set('');
          this.channelValue.set(ch ?? '');
          this.selectedAssignees.set([]);
        }
        this.assigneeQuery.set('');
        this.assigneeOptions.set([]);
        this.codeTouched.set(false);
        this.titleTouched.set(false);
        this.descriptionTouched.set(false);
        const wsId = this.workspaceStore.selectedWorkspace()?.id;
        if (wsId) {
          void firstValueFrom(this.channelsService.loadWithMembership(wsId)).then(chs => {
            if (seq !== this.channelsSeq) return;
            this.availableChannels.set(chs);
          });
        }
      },
      { allowSignalWrites: true }
    );
  }

  async onAssigneeQueryChange(value: string): Promise<void> {
    this.assigneeQuery.set(value);
    const q = value.trim();
    if (q.length < 3) {
      this.assigneeOptions.set([]);
      return;
    }
    const seq = ++this.searchSeq;
    const wsId = this.workspaceStore.selectedWorkspace()?.id;
    if (!wsId) return;
    await new Promise(r => setTimeout(r, 300));
    if (seq !== this.searchSeq) return;
    try {
      const members = await firstValueFrom(this.tasksService.searchMembers(wsId, q, 10));
      if (seq !== this.searchSeq) return;
      const selectedIds = new Set(this.selectedAssignees().map(a => a.id));
      this.assigneeOptions.set(members.filter(m => !selectedIds.has(m.userId)));
    } catch {
      if (seq === this.searchSeq) this.assigneeOptions.set([]);
    }
  }

  selectAssignee(member: WorkspaceMemberDto): void {
    if (this.selectedAssignees().some(a => a.id === member.userId)) return;
    this.selectedAssignees.update(list => [
      ...list,
      { id: member.userId, name: member.name, initials: TextUtils.initialsOf(member.name) },
    ]);
    this.assigneeQuery.set('');
    this.assigneeOptions.set([]);
  }

  removeAssignee(id: string): void {
    this.selectedAssignees.update(list => list.filter(a => a.id !== id));
  }

  initials(name: string): string {
    return TextUtils.initialsOf(name);
  }

  hasChannel(id: string): boolean {
    if (!id) return false;
    return this.availableChannels().some(c => c.id === id);
  }

  onConfirm(): void {
    this.codeTouched.set(true);
    this.titleTouched.set(true);
    this.descriptionTouched.set(true);
    if (this.isFormInvalid()) return;
    const code = this.codeValue().trim();
    const title = this.titleValue().trim();
    const priorityMap: Record<TaskPriority, 'LOW' | 'MEDIUM' | 'HIGH'> = {
      low: 'LOW',
      medium: 'MEDIUM',
      high: 'HIGH',
    };
    const statusMap: Record<TaskStatus, 'TODO' | 'IN_PROGRESS' | 'DONE'> = {
      todo: 'TODO',
      in_progress: 'IN_PROGRESS',
      done: 'DONE',
    };
    const base: CreateTaskDto = {
      code,
      title,
      description: this.descriptionValue().trim() || undefined,
      priority: priorityMap[this.priorityValue()],
      dueDate: this.dueDateValue() || undefined,
      channelId: this.channelValue() || null,
      messageId: this.initialMessageId() || null,
      assigneeIds: this.selectedAssignees().map(a => a.id),
    };
    if (this.mode() === 'edit') {
      const dto: UpdateTaskDto = { ...base, status: statusMap[this.statusValue()] };
      this.confirmed.emit(dto);
    } else {
      this.confirmed.emit(base);
    }
  }
}
