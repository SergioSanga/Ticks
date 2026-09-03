import { ChangeDetectionStrategy, Component, OnInit, computed, inject } from '@angular/core';
import { Router } from '@angular/router';
import { WorkspaceRailComponent } from '../../../workspace/components/workspace-rail/workspace-rail.component';
import { TaskFilterSidebarComponent } from '../../components/task-filter-sidebar/task-filter-sidebar.component';
import { ButtonComponent } from '../../../../shared/components/button';
import { UserHeaderComponent } from '../../../../shared/components/user-header/user-header.component';
import { TasksStore } from '../../store/tasks.store';
import { Task, TaskFilter } from '../../models/task.model';
import { AuthStore } from '../../../auth/store/auth.store';
import { WorkspaceStore } from '../../../workspace/store/workspace.store';
import { RailDestination, AvatarColor } from '../../../workspace/models/chat-view.model';

import { RAIL_ITEMS } from '../../../workspace/data/rail-nav';
import { TaskDatePipe } from '../../pipes/task-date.pipe';

@Component({
  selector: 'app-tasks',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    WorkspaceRailComponent,
    TaskFilterSidebarComponent,
    ButtonComponent,
    TaskDatePipe,
    UserHeaderComponent,
  ],
  templateUrl: './tasks.component.html',
  styleUrl: './tasks.component.scss',
})
export class TasksComponent implements OnInit {
  private readonly router = inject(Router);
  private readonly authStore = inject(AuthStore);
  private readonly workspaceStore = inject(WorkspaceStore);
  readonly tasksStore = inject(TasksStore);

  readonly railItems = RAIL_ITEMS;
  readonly activeRail = RailDestination.Tasks;

  readonly railWorkspace = computed(() => {
    const ws = this.workspaceStore.selectedWorkspace();
    const name = ws?.name ?? 'Mi workspace';
    const initial = name.trim().charAt(0).toUpperCase() || 'W';
    return { name, initial, memberCount: ws?.memberCount ?? 0 };
  });

  readonly profile = computed(() => {
    const name = this.authStore.user()?.name ?? '';
    const initials = name
      .split(' ')
      .map(p => p.charAt(0).toUpperCase())
      .slice(0, 2)
      .join('');
    return { initials: initials || 'U', color: AvatarColor.Blurple };
  });

  async ngOnInit(): Promise<void> {
    await this.workspaceStore.loadWorkspaces();
  }

  onFilterSelected(filter: TaskFilter): void {
    this.tasksStore.setFilter(filter);
  }

  onSearchChanged(query: string): void {
    this.tasksStore.setSearchQuery(query);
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
    void task;
  }

  onCreateTask(): void {
    void this.router.navigate;
  }
}
