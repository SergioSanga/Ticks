import { computed, inject } from '@angular/core';
import { patchState, signalStore, withComputed, withMethods, withState } from '@ngrx/signals';
import { Task, TaskFilter, TaskPriority, TaskStatus } from '../models/task.model';
import { TASKS_MOCK } from '../data/tasks.mock';
import { AuthStore } from '../../auth/store/auth.store';

export interface TasksState {
  readonly tasks: readonly Task[];
  readonly filter: TaskFilter;
  readonly searchQuery: string;
}

const initialTasksState: TasksState = {
  tasks: TASKS_MOCK,
  filter: 'all',
  searchQuery: '',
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
        const currentUserId = authStore.user()?.id ?? 'u1';

        let filtered = tasks;

        switch (filter) {
          case 'my':
            filtered = filtered.filter(t => t.assignees.some(a => a.id === currentUserId));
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
              t.id.toLowerCase().includes(q) ||
              t.title.toLowerCase().includes(q) ||
              t.status.toLowerCase().includes(q) ||
              statusLabel.includes(q) ||
              t.priority.toLowerCase().includes(q) ||
              priorityLabel.includes(q)
            );
          });
        }

        return filtered;
      }),
      counts: computed((): Record<TaskFilter, number> => {
        const tasks = store.tasks();
        const currentUserId = authStore.user()?.id ?? 'u1';
        return {
          my: tasks.filter(t => t.assignees.some(a => a.id === currentUserId)).length,
          all: tasks.length,
          todo: tasks.filter(t => t.status === 'todo').length,
          in_progress: tasks.filter(t => t.status === 'in_progress').length,
          done: tasks.filter(t => t.status === 'done').length,
        } satisfies Record<TaskFilter, number>;
      }),
    };
  }),
  withMethods(store => ({
    setFilter(filter: TaskFilter): void {
      patchState(store, { filter });
    },
    setSearchQuery(query: string): void {
      patchState(store, { searchQuery: query });
    },
    setTasks(tasks: readonly Task[]): void {
      patchState(store, { tasks });
    },
  }))
);
