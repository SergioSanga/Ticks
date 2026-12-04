import { computed, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { patchState, signalStore, withComputed, withMethods, withState } from '@ngrx/signals';
import { firstValueFrom } from 'rxjs';
import { Task, TaskFilter, TaskPriority, TaskStatus } from '../models/task.model';
import { AuthStore } from '../../auth/store/auth.store';
import { WorkspaceStore } from '../../workspace/store/workspace.store';
import {
  CreateTaskDto,
  TaskDto,
  TaskScope,
  TasksService,
  UpdateTaskDto,
} from '../services/tasks.service';
import { TextUtils } from '../../../utils';

export interface TasksState {
  readonly tasks: readonly Task[];
  readonly channelId: string | null;
  readonly filter: TaskFilter;
  readonly searchQuery: string;
  readonly isLoading: boolean;
  readonly error: string | null;
}

const initialTasksState: TasksState = {
  tasks: [],
  channelId: null,
  filter: 'my',
  searchQuery: '',
  isLoading: false,
  error: null,
};

const statusLabels: Record<TaskStatus, string> = {
  todo: 'por hacer',
  in_progress: 'en progreso',
  done: 'completada',
};

const priorityLabels: Record<TaskPriority, string> = {
  low: 'baja',
  medium: 'media',
  high: 'alta',
};

const toTaskError = (error: unknown): string => {
  if (error instanceof HttpErrorResponse) {
    return error.error?.message ?? error.message ?? 'Ocurrió un error inesperado.';
  }
  if (error instanceof Error) {
    return error.message || 'Ocurrió un error inesperado.';
  }
  return typeof error === 'string' && error.trim().length > 0
    ? error
    : 'Ocurrió un error inesperado.';
};

const mapStatus = (s: TaskDto['status']): TaskStatus => {
  switch (s) {
    case 'TODO':
      return 'todo';
    case 'IN_PROGRESS':
      return 'in_progress';
    case 'DONE':
      return 'done';
    default:
      return 'todo';
  }
};

const mapPriority = (p: TaskDto['priority']): TaskPriority => {
  switch (p) {
    case 'LOW':
      return 'low';
    case 'MEDIUM':
      return 'medium';
    case 'HIGH':
      return 'high';
    default:
      return 'medium';
  }
};

const toTask = (dto: TaskDto): Task => ({
  id: dto.id,
  code: dto.code,
  title: dto.title,
  status: mapStatus(dto.status),
  priority: mapPriority(dto.priority),
  dueDate: dto.dueDate ?? '',
  assignees: dto.assignees.map(a => ({
    id: a.userId,
    name: a.name ?? a.username ?? a.userId,
    initials: TextUtils.initialsOf(a.name ?? a.username ?? ''),
  })),
  workspaceId: dto.workspaceId,
  description: dto.description ?? '',
  createdBy: dto.createdBy,
  createdByName: dto.createdByName ?? dto.createdByUsername ?? '',
  channelId: dto.channelId ?? null,
  messageId: dto.messageId ?? null,
  createdAt: dto.createdAt,
  updatedAt: dto.updatedAt,
});

export const TasksStore = signalStore(
  { providedIn: 'root' },
  withState(initialTasksState),
  withComputed(store => {
    const authStore = inject(AuthStore);
    return {
      filteredTasks: computed(() => {
        const tasks = store.tasks();
        const filter = store.filter();
        const q = store.searchQuery().toLowerCase().trim();
        const currentUserId = authStore.user()?.id ?? '';
        let filtered = tasks;
        switch (filter) {
          case 'my':
            filtered = filtered.filter(
              t => t.createdBy === currentUserId || t.assignees.some(a => a.id === currentUserId)
            );
            break;
          case 'todo':
          case 'in_progress':
          case 'done':
            filtered = filtered.filter(t => t.status === filter);
            break;
          case 'all':
            break;
          default: {
            const _exhaustive: never = filter;
            void _exhaustive;
            break;
          }
        }
        if (q) {
          filtered = filtered.filter(t => {
            const statusLabel = statusLabels[t.status];
            const priorityLabel = priorityLabels[t.priority];
            return (
              t.code.toLowerCase().includes(q) ||
              t.title.toLowerCase().includes(q) ||
              t.status.toLowerCase().includes(q) ||
              statusLabel.includes(q) ||
              t.priority.toLowerCase().includes(q) ||
              priorityLabel.includes(q)
            );
          });
        }
        return [...filtered].sort((a, b) => {
          const aDone = a.status === 'done';
          const bDone = b.status === 'done';
          if (aDone && !bDone) return 1;
          if (!aDone && bDone) return -1;
          if (!a.dueDate && !b.dueDate) {
            const da = a.updatedAt ?? a.createdAt ?? '';
            const db = b.updatedAt ?? b.createdAt ?? '';
            return db.localeCompare(da);
          }
          if (!a.dueDate) return 1;
          if (!b.dueDate) return -1;
          return a.dueDate.localeCompare(b.dueDate);
        });
      }),
      counts: computed((): Record<TaskFilter, number> => {
        const tasks = store.tasks();
        const currentUserId = authStore.user()?.id ?? '';
        let my = 0;
        let todo = 0;
        let in_progress = 0;
        let done = 0;
        for (const t of tasks) {
          if (t.createdBy === currentUserId || t.assignees.some(a => a.id === currentUserId)) my++;
          if (t.status === 'todo') todo++;
          else if (t.status === 'in_progress') in_progress++;
          else if (t.status === 'done') done++;
        }
        return { my, all: tasks.length, todo, in_progress, done } satisfies Record<
          TaskFilter,
          number
        >;
      }),
    };
  }),
  withMethods(
    (store, tasksService = inject(TasksService), workspaceStore = inject(WorkspaceStore)) => {
      let loadSequence = 0;
      const workspaceId = (): string => workspaceStore.selectedWorkspace()?.id ?? '';
      return {
        setFilter(filter: TaskFilter): void {
          patchState(store, { filter });
        },
        setSearchQuery(query: string): void {
          patchState(store, { searchQuery: query });
        },
        setTasks(tasks: readonly Task[]): void {
          patchState(store, { tasks });
        },
        reset(): void {
          ++loadSequence;
          patchState(store, initialTasksState);
        },
        async loadTasks(scope: TaskScope = 'ALL', channelId: string | null = null): Promise<void> {
          const sequence = ++loadSequence;
          const wsId = workspaceId();
          patchState(store, { tasks: [], channelId, isLoading: !!wsId, error: null });
          if (!wsId) return;
          try {
            const dtos = await firstValueFrom(tasksService.getTasks(wsId, scope, channelId));
            if (sequence !== loadSequence || workspaceId() !== wsId) return;
            patchState(store, { tasks: dtos.map(toTask), isLoading: false });
          } catch (error) {
            if (sequence !== loadSequence || workspaceId() !== wsId) return;
            patchState(store, { tasks: [], isLoading: false, error: toTaskError(error) });
          }
        },
        async createTask(dto: CreateTaskDto): Promise<boolean> {
          const sequence = loadSequence;
          const wsId = workspaceId();
          if (!wsId) return false;
          patchState(store, { isLoading: true, error: null });
          try {
            const created = await firstValueFrom(tasksService.createTask(wsId, dto));
            if (sequence !== loadSequence || workspaceId() !== wsId) return false;
            patchState(store, state => ({
              tasks:
                !state.channelId || created.channelId === state.channelId
                  ? [...state.tasks, toTask(created)]
                  : state.tasks,
              isLoading: false,
            }));
            return true;
          } catch (error) {
            if (sequence !== loadSequence || workspaceId() !== wsId) return false;
            patchState(store, { isLoading: false, error: toTaskError(error) });
            return false;
          }
        },
        async updateTask(taskId: string, dto: UpdateTaskDto): Promise<boolean> {
          const sequence = loadSequence;
          const wsId = workspaceId();
          if (!wsId) return false;
          patchState(store, { isLoading: true, error: null });
          try {
            const updated = await firstValueFrom(tasksService.updateTask(wsId, taskId, dto));
            const mapped = toTask(updated);
            if (sequence !== loadSequence || workspaceId() !== wsId) return false;
            patchState(store, state => ({
              tasks: state.tasks
                .map(t => (t.id === taskId ? mapped : t))
                .filter(t => !state.channelId || t.channelId === state.channelId),
              isLoading: false,
            }));
            return true;
          } catch (error) {
            if (sequence !== loadSequence || workspaceId() !== wsId) return false;
            patchState(store, { isLoading: false, error: toTaskError(error) });
            return false;
          }
        },
        async deleteTask(taskId: string): Promise<boolean> {
          const sequence = loadSequence;
          const wsId = workspaceId();
          if (!wsId) return false;
          patchState(store, { isLoading: true, error: null });
          try {
            await firstValueFrom(tasksService.deleteTask(wsId, taskId));
            if (sequence !== loadSequence || workspaceId() !== wsId) return false;
            patchState(store, state => ({
              tasks: state.tasks.filter(t => t.id !== taskId),
              isLoading: false,
            }));
            return true;
          } catch (error) {
            if (sequence !== loadSequence || workspaceId() !== wsId) return false;
            patchState(store, { isLoading: false, error: toTaskError(error) });
            return false;
          }
        },
        clearError(): void {
          patchState(store, { error: null });
        },
      };
    }
  )
);
