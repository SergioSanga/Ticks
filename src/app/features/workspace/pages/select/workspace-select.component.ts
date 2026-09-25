import { ChangeDetectionStrategy, Component, OnInit, computed, inject } from '@angular/core';
import { ButtonComponent } from '@shared/components/button';
import { AuthStore } from '../../../auth/store/auth.store';
import { WorkspaceStore } from '../../store/workspace.store';
import { Workspace } from '../../../../models';
import { getWorkspaceRoleKey, getWorkspaceRoleLabel } from '../../../../utils';

@Component({
  selector: 'app-workspace-select',
  standalone: true,
  imports: [ButtonComponent],
  templateUrl: './workspace-select.component.html',
  styleUrl: './workspace-select.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class WorkspaceSelectComponent implements OnInit {
  private readonly workspaceStore = inject(WorkspaceStore);
  private readonly authStore = inject(AuthStore);

  readonly isLoading = computed(() => this.workspaceStore.isLoading());
  readonly error = computed(() => this.workspaceStore.error());
  readonly hasWorkspaces = computed(() => this.workspaceStore.hasWorkspaces());
  readonly workspaces = computed(() => this.workspaceStore.workspaces());

  readonly userInitials = computed(() => {
    const name = this.authStore.user()?.name ?? '';
    return name
      .split(' ')
      .map(part => part.charAt(0).toUpperCase())
      .slice(0, 2)
      .join('');
  });

  readonly userName = computed(() => this.authStore.user()?.name ?? '');

  ngOnInit(): void {
    void this.workspaceStore.loadWorkspaces();
  }

  getWorkspaceRole(workspace: { ownerId: string; role?: string | null }): string {
    return getWorkspaceRoleLabel(workspace.role ?? null, workspace.ownerId, this.authStore.user()?.id);
  }

  getWorkspaceRoleKey(workspace: { ownerId: string; role?: string | null }): 'owner' | 'admin' | 'member' {
    return getWorkspaceRoleKey(workspace.role ?? null, workspace.ownerId, this.authStore.user()?.id);
  }

  onSelectWorkspace(workspaceId: string): void {
    const workspace = this.workspaceStore.workspaces().find(item => item.id === workspaceId);
    if (!workspace) return;

    void this.workspaceStore.selectWorkspace(workspace);
  }

  onRetry(): void {
    void this.workspaceStore.loadWorkspaces();
  }

  onLogout(): void {
    void this.authStore.logout();
  }

  trackByWorkspaceId(_: number, workspace: Workspace): string {
    return workspace.id;
  }
}
