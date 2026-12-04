import { ChangeDetectionStrategy, Component, OnInit, computed, inject } from '@angular/core';
import { ButtonComponent } from '@shared/components/button';
import { UserChipComponent } from '@shared/components/user-chip';
import { AuthStore } from '../../../auth/store/auth.store';
import { WorkspaceStore } from '../../store/workspace.store';
import { Workspace } from '../../../../models';
import { getWorkspaceRoleKey, getWorkspaceRoleLabel } from '../../../../utils';

@Component({
  selector: 'app-workspace-select',
  standalone: true,
  imports: [ButtonComponent, UserChipComponent],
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

  ngOnInit(): void {
    void this.workspaceStore.loadWorkspaces();
  }

  getWorkspaceRole(workspace: { ownerId: string; role?: string | null }): string {
    return getWorkspaceRoleLabel(
      workspace.role ?? null,
      workspace.ownerId,
      this.authStore.user()?.id
    );
  }

  getWorkspaceRoleKey(workspace: {
    ownerId: string;
    role?: string | null;
  }): 'owner' | 'admin' | 'member' {
    return getWorkspaceRoleKey(
      workspace.role ?? null,
      workspace.ownerId,
      this.authStore.user()?.id
    );
  }

  onSelectWorkspace(workspaceId: string): void {
    const workspace = this.workspaceStore.workspaces().find(item => item.id === workspaceId);
    if (!workspace) return;

    void this.workspaceStore.selectWorkspace(workspace);
  }

  onRetry(): void {
    void this.workspaceStore.loadWorkspaces();
  }

  trackByWorkspaceId(_: number, workspace: Workspace): string {
    return workspace.id;
  }
}
