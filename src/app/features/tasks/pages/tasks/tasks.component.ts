import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { WorkspaceRailComponent } from '../../../workspace/components/workspace-rail/workspace-rail.component';
import { TaskFilterSidebarComponent } from '../../components/task-filter-sidebar/task-filter-sidebar.component';
import { ButtonComponent } from '../../../../shared/components/button';
import { UserHeaderComponent } from '../../../../shared/components/user-header/user-header.component';
import { TaskModalComponent } from '../../components/task-modal/task-modal.component';
import { TaskDetailAsideComponent } from '../../components/task-detail-aside/task-detail-aside.component';
import { ModalComponent } from '../../../../shared/components/modal/modal.component';
import { TasksStore } from '../../store/tasks.store';
import { Task, TaskFilter } from '../../models/task.model';
import type { CreateTaskDto, UpdateTaskDto } from '../../services/tasks.service';
import type { Workspace } from '../../../../models';
import { AuthStore } from '../../../auth/store/auth.store';
import { WorkspaceStore } from '../../../workspace/store/workspace.store';
import { RailDestination, AvatarColor } from '../../../workspace/models/chat-view.model';
import { Router } from '@angular/router';
import { FULL_ROUTES } from '../../../../core/constants';
import { TextUtils } from '../../../../utils';

import { RAIL_ITEMS } from '../../../workspace/data/rail-nav';
import { TaskDatePipe } from '../../pipes/task-date.pipe';
import { TaskCodePipe } from '../../../../shared/pipes/task-code.pipe';
import { CapitalizePipe } from '../../../../shared/pipes/capitalize.pipe';
import { DueDateUrgencyPipe } from '../../../../shared/pipes/due-date-urgency.pipe';
import { DueDateBadgeDirective } from '../../../../shared/directives/due-date-badge.directive';
import { ToastComponent } from '../../../../shared/components/toast/toast.component';

@Component({
  selector: 'app-tasks',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    WorkspaceRailComponent,
    TaskFilterSidebarComponent,
    ButtonComponent,
    ModalComponent,
    TaskDatePipe,
    TaskCodePipe,
    CapitalizePipe,
    DueDateUrgencyPipe,
    DueDateBadgeDirective,
    UserHeaderComponent,
    TaskModalComponent,
    TaskDetailAsideComponent,
    ToastComponent,
  ],
  templateUrl: './tasks.component.html',
  styleUrl: './tasks.component.scss',
})
export class TasksComponent implements OnInit {
  private readonly router = inject(Router);
  private readonly authStore = inject(AuthStore);
  readonly workspaceStore = inject(WorkspaceStore);
  readonly tasksStore = inject(TasksStore);
  protected readonly Math = Math;

  readonly toastVisible = signal(false);
  readonly toastMessage = signal('');
  private toastTimer: ReturnType<typeof setTimeout> | null = null;

  readonly taskModalOpen = signal(false);
  readonly taskModalMode = signal<'create' | 'edit'>('create');
  readonly selectedTask = signal<Task | null>(null);
  readonly detailOpen = signal(false);
  readonly detailTask = signal<Task | null>(null);
  readonly deleteModal = signal<{ open: boolean; data: Task | null; loading: boolean }>({
    open: false,
    data: null,
    loading: false,
  });

  readonly pageSize = 10;
  readonly currentPage = signal(1);

  readonly totalPages = computed(() =>
    Math.max(1, Math.ceil(this.tasksStore.filteredTasks().length / this.pageSize))
  );
  readonly paginatedTasks = computed(() => {
    const all = this.tasksStore.filteredTasks();
    const page = Math.min(this.currentPage(), this.totalPages());
    const start = (page - 1) * this.pageSize;
    return all.slice(start, start + this.pageSize);
  });
  readonly paginationRange = computed(() => {
    const total = this.totalPages();
    const current = Math.min(this.currentPage(), total);
    const start = Math.max(1, Math.min(current - 2, total - 4));
    const end = Math.min(total, start + 4);
    const range: number[] = [];
    for (let i = start; i <= end; i++) range.push(i);
    return range;
  });

  readonly railItems = RAIL_ITEMS;
  readonly activeRail = RailDestination.Tasks;

  readonly railWorkspace = computed(() => {
    const ws = this.workspaceStore.selectedWorkspace();
    const name = ws?.name ?? 'Mi workspace';
    const initial = name.trim().charAt(0).toUpperCase() || 'W';
    return { name, initial, memberCount: ws?.memberCount ?? 0 };
  });

  readonly currentUserId = computed(() => this.authStore.user()?.id ?? '');

  readonly profile = computed(() => {
    const name = this.authStore.user()?.name ?? '';
    return { initials: TextUtils.initialsOf(name), color: AvatarColor.Blurple };
  });

  canDelete(task: Task): boolean {
    return !!task.createdBy && task.createdBy === this.currentUserId();
  }

  gestorInitials(task: Task): string {
    return TextUtils.initialsOf(task.createdByName ?? '');
  }

  async ngOnInit(): Promise<void> {
    await this.workspaceStore.loadWorkspaces();
    await this.tasksStore.loadTasks('ALL');
  }

  onFilterSelected(filter: TaskFilter): void {
    this.tasksStore.setFilter(filter);
    this.currentPage.set(1);
  }

  onSearchChanged(query: string): void {
    this.tasksStore.setSearchQuery(query);
    this.currentPage.set(1);
  }

  goToPage(page: number): void {
    const total = this.totalPages();
    this.currentPage.set(Math.max(1, Math.min(page, total)));
  }

  nextPage(): void {
    this.goToPage(this.currentPage() + 1);
  }

  prevPage(): void {
    this.goToPage(this.currentPage() - 1);
  }

  statusLabel(status: Task['status']): string {
    switch (status) {
      case 'todo':
        return 'Por hacer';
      case 'in_progress':
        return 'En progreso';
      case 'done':
        return 'Completada';
      default: {
        const _exhaustive: never = status;
        return _exhaustive;
      }
    }
  }

  priorityLabel(priority: Task['priority']): string {
    switch (priority) {
      case 'low':
        return 'Baja';
      case 'medium':
        return 'Media';
      case 'high':
        return 'Alta';
      default: {
        const _exhaustive: never = priority;
        return _exhaustive;
      }
    }
  }

  onViewTask(task: Task): void {
    this.detailTask.set(task);
    this.detailOpen.set(true);
  }

  onEditTask(task: Task): void {
    this.selectedTask.set(task);
    this.taskModalMode.set('edit');
    this.taskModalOpen.set(true);
  }

  onCreateTask(): void {
    this.selectedTask.set(null);
    this.taskModalMode.set('create');
    this.taskModalOpen.set(true);
  }

  onCloseTaskModal(): void {
    this.taskModalOpen.set(false);
  }

  async onConfirmTaskModal(dto: CreateTaskDto | UpdateTaskDto): Promise<void> {
    if (this.taskModalMode() === 'create') {
      const ok = await this.tasksStore.createTask(dto as CreateTaskDto);
      if (ok) {
        this.taskModalOpen.set(false);
        this.showToast('Tarea creada');
      } else {
        this.showToast(this.tasksStore.error() ?? 'No se pudo crear la tarea');
      }
    } else {
      const task = this.selectedTask();
      if (!task) return;
      const ok = await this.tasksStore.updateTask(task.id, dto as UpdateTaskDto);
      if (ok) {
        this.taskModalOpen.set(false);
        this.showToast('Tarea actualizada');
      } else {
        this.showToast(this.tasksStore.error() ?? 'No se pudo actualizar la tarea');
      }
    }
  }

  onCloseDetail(): void {
    this.detailOpen.set(false);
  }

  onEditFromDetail(task: Task): void {
    this.detailOpen.set(false);
    this.onEditTask(task);
  }

  onDeleteTask(task: Task): void {
    if (!this.canDelete(task)) return;
    this.deleteModal.set({ open: true, data: task, loading: false });
  }

  closeDeleteModal(): void {
    this.deleteModal.set({ open: false, data: null, loading: false });
  }

  async confirmDelete(): Promise<void> {
    const task = this.deleteModal().data;
    if (!task) return;
    this.deleteModal.update(m => ({ ...m, loading: true }));
    const ok = await this.tasksStore.deleteTask(task.id);
    if (ok) {
      this.closeDeleteModal();
      this.showToast('Tarea eliminada');
    } else {
      this.deleteModal.update(m => ({ ...m, loading: false }));
      this.showToast(this.tasksStore.error() ?? 'No se pudo eliminar la tarea');
    }
  }

  onGoToMessage(task: Task): void {
    if (!task.channelId || !task.messageId) return;
    void this.router.navigate([FULL_ROUTES.MESSAGES], {
      queryParams: { channelId: task.channelId, messageId: task.messageId },
    });
  }

  async onWorkspaceSelected(workspace: Workspace): Promise<void> {
    try {
      this.workspaceStore.setSelectedWorkspace(workspace);
      this.showToast(`Trabajando en ${workspace.name}`);
      void this.tasksStore.loadTasks('ALL');
    } catch {
      this.showToast('No se pudo cambiar de workspace');
    }
  }

  private showToast(message: string): void {
    if (this.toastTimer) clearTimeout(this.toastTimer);
    this.toastMessage.set(message);
    this.toastVisible.set(true);
    this.toastTimer = setTimeout(() => this.toastVisible.set(false), 2000);
  }
}
