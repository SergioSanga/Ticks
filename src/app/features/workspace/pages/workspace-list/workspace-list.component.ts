import { ResponsiveSidebarComponent } from '../../../../shared/components/responsive-sidebar/responsive-sidebar.component';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { AuthStore } from '../../../auth/store/auth.store';
import { WorkspaceStore } from '../../store/workspace.store';
import { ModalComponent } from '../../../../shared/components/modal/modal.component';
import { ButtonComponent } from '../../../../shared/components/button/button.component';
import { ToastComponent } from '../../../../shared/components/toast/toast.component';
import { WorkspaceRailComponent } from '../../components/workspace-rail/workspace-rail.component';
import {
  WorkspaceFilterSidebarComponent,
  FilterOption,
} from '../../components/workspace-filter-sidebar/workspace-filter-sidebar.component';
import { UserHeaderComponent } from '../../../../shared/components/user-header/user-header.component';
import { WorkspaceFilter } from '../../models/workspace-filter.model';
import { Workspace } from '../../../../models';
import { WorkspaceMemberDto } from '../../services/workspace.service';
import { RailDestination, AvatarColor } from '../../models/chat-view.model';
import { buildInviteUrl } from '../../utils/join.utils';
import { getWorkspaceRoleKey, getWorkspaceRoleLabel } from '../../../../utils';
import { RAIL_ITEMS } from '../../data/rail-nav';
import { WorkspaceDetailsPanelComponent } from '../../components/workspace-details-panel/workspace-details-panel.component';

interface ModalState<T> {
  open: boolean;
  data: T | null;
  name: string;
  loading: boolean;
  error: string | null;
}

const initialModalState = <T>(): ModalState<T> => ({
  open: false,
  data: null,
  name: '',
  loading: false,
  error: null,
});

@Component({
  selector: 'app-workspace-list',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    ResponsiveSidebarComponent,
    ModalComponent,
    ButtonComponent,
    ToastComponent,
    WorkspaceRailComponent,
    WorkspaceFilterSidebarComponent,
    UserHeaderComponent,
    WorkspaceDetailsPanelComponent,
  ],
  templateUrl: './workspace-list.component.html',
  styleUrl: './workspace-list.component.scss',
})
export class WorkspaceListComponent implements OnInit {
  private readonly authStore = inject(AuthStore);
  readonly workspaceStore = inject(WorkspaceStore);
  private readonly destroyRef = inject(DestroyRef);

  readonly createModal = signal<ModalState<Workspace>>(initialModalState());
  readonly editModal = signal<ModalState<Workspace>>(initialModalState());
  readonly deleteModal = signal<ModalState<Workspace>>(initialModalState());
  readonly detailsWorkspace = signal<Workspace | null>(null);

  readonly toastVisible = signal(false);
  readonly toastMessage = signal('');
  private toastTimer: ReturnType<typeof setTimeout> | null = null;

  readonly pageSize = 10;
  readonly currentPage = signal(1);
  protected readonly Math = Math;

  readonly currentUserId = computed(() => this.authStore.user()?.id ?? '');

  constructor() {
    this.destroyRef.onDestroy(() => {
      if (this.toastTimer) clearTimeout(this.toastTimer);
    });
  }

  readonly railItems = RAIL_ITEMS;
  readonly activeRail = RailDestination.Workspaces;

  readonly railWorkspace = computed(() => {
    const ws = this.workspaceStore.selectedWorkspace();
    const name = ws?.name ?? '';
    const initial = name.trim().charAt(0).toUpperCase() || '?';
    return { name, initial, memberCount: ws?.memberCount ?? 0 };
  });

  readonly profile = computed(() => {
    const name = this.authStore.user()?.name ?? '';
    const initials = name
      .split(' ')
      .map(p => p.charAt(0).toUpperCase())
      .slice(0, 2)
      .join('');
    return { initials, color: AvatarColor.Blurple };
  });

  readonly visibleWorkspaces = computed(() => {
    const userId = this.authStore.user()?.id;
    const filter = this.workspaceStore.filter();
    const query = this.workspaceStore.searchQuery().toLowerCase();
    return this.workspaceStore.workspaces().filter(w => {
      if (filter === 'owned' && w.ownerId !== userId) return false;
      if (filter === 'member' && w.ownerId === userId) return false;
      if (query && !w.name.toLowerCase().includes(query)) return false;
      return true;
    });
  });

  readonly totalPages = computed(() =>
    Math.max(1, Math.ceil(this.visibleWorkspaces().length / this.pageSize))
  );
  readonly paginatedWorkspaces = computed(() => {
    const all = this.visibleWorkspaces();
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

  readonly filters = computed<FilterOption[]>(() => {
    const userId = this.authStore.user()?.id;
    const owned = this.workspaceStore.workspaces().filter(w => w.ownerId === userId).length;
    const member = this.workspaceStore.workspaces().filter(w => w.ownerId !== userId).length;
    return [
      {
        id: 'all',
        label: 'Todos los workspaces',
        icon: 'hash',
        count: this.workspaceStore.workspaces().length,
      },
      { id: 'owned', label: 'Creados por mí', icon: 'check', count: owned },
      { id: 'member', label: 'Donde soy miembro', icon: 'lock', count: member },
    ];
  });

  ngOnInit(): void {
    void this.workspaceStore.loadWorkspaces();
  }

  onFilterSelected(filter: WorkspaceFilter): void {
    this.workspaceStore.setFilter(filter);
    this.currentPage.set(1);
  }

  onSearchChanged(query: string): void {
    this.workspaceStore.setSearchQuery(query);
    this.currentPage.set(1);
  }

  isOwner(workspace: Workspace): boolean {
    return workspace.ownerId === this.authStore.user()?.id;
  }

  getRoleLabel(workspace: Workspace): string {
    return getWorkspaceRoleLabel(
      workspace.role ?? null,
      workspace.ownerId,
      this.authStore.user()?.id
    );
  }

  getRoleKey(workspace: Workspace): 'owner' | 'admin' | 'member' {
    return getWorkspaceRoleKey(
      workspace.role ?? null,
      workspace.ownerId,
      this.authStore.user()?.id
    );
  }

  isSelected(workspace: Workspace): boolean {
    return workspace.id === this.workspaceStore.selectedWorkspace()?.id;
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

  onInviteLink(workspace: Workspace): void {
    const url = buildInviteUrl(workspace.inviteCode ?? null);
    if (url && navigator.clipboard?.writeText) {
      void navigator.clipboard.writeText(url).then(() => {
        this.showToast('Enlace copiado');
      });
    }
  }

  onEditWorkspace(workspace: Workspace): void {
    this.editModal.set({
      open: true,
      data: workspace,
      name: workspace.name,
      loading: false,
      error: null,
    });
  }

  onDeleteWorkspace(workspace: Workspace): void {
    this.deleteModal.set({ open: true, data: workspace, name: '', loading: false, error: null });
  }

  onViewDetails(workspace: Workspace): void {
    this.detailsWorkspace.set(workspace);
    void this.workspaceStore.loadMembers(workspace.id);
  }

  onCloseDetails(): void {
    this.detailsWorkspace.set(null);
    this.workspaceStore.clearMembers();
  }

  async onRemoveMember(member: WorkspaceMemberDto): Promise<void> {
    const workspace = this.detailsWorkspace();
    if (!workspace) return;
    await this.removeMember(workspace, member);
  }

  private async removeMember(workspace: Workspace, member: WorkspaceMemberDto): Promise<void> {
    const success = await this.workspaceStore.removeMember(workspace.id, member.userId);
    if (success) {
      this.showToast('Miembro eliminado');
    } else {
      this.showToast(this.workspaceStore.membersError() ?? 'No se pudo eliminar al miembro');
    }
  }

  onCopyPanelInvite(): void {
    const workspace = this.detailsWorkspace();
    if (workspace) this.onInviteLink(workspace);
  }

  onRetryMembers(): void {
    const workspace = this.detailsWorkspace();
    if (workspace) void this.workspaceStore.loadMembers(workspace.id);
  }

  private readonly actionHandlers: Record<string, (ws: Workspace) => void> = {
    switch: ws => void this.onSwitchWorkspace(ws),
    invite: ws => this.onInviteLink(ws),
    edit: ws => this.onEditWorkspace(ws),
    delete: ws => this.onDeleteWorkspace(ws),
  };

  async onSwitchWorkspace(workspace: Workspace): Promise<void> {
    try {
      await this.workspaceStore.selectWorkspace(workspace);
      this.showToast(`Trabajando en ${workspace.name}`);
    } catch {
      this.showToast('No se pudo cambiar de workspace');
    }
  }

  onActionTriggered(event: { row: string; action: string }): void {
    const workspace = this.workspaceStore.workspaces().find(w => w.id === event.row);
    if (!workspace) return;
    this.actionHandlers[event.action]?.(workspace);
  }

  openCreateModal(): void {
    this.createModal.set({ open: true, data: null, name: '', loading: false, error: null });
  }

  closeCreateModal(): void {
    this.createModal.set(initialModalState());
  }

  onCreateNameInput(event: Event): void {
    const name = (event.target as HTMLInputElement).value;
    this.createModal.update(m => ({ ...m, name }));
  }

  async confirmCreate(): Promise<void> {
    const { name } = this.createModal();
    if (name.trim().length < 2) return;

    this.createModal.update(m => ({ ...m, loading: true, error: null }));
    const success = await this.workspaceStore.createWorkspace(name.trim());

    if (success) {
      this.closeCreateModal();
      this.showToast('Workspace creado');
    } else {
      this.createModal.update(m => ({ ...m, loading: false, error: this.workspaceStore.error() }));
    }
  }

  closeEditModal(): void {
    this.editModal.set(initialModalState());
  }

  onEditNameInput(event: Event): void {
    const name = (event.target as HTMLInputElement).value;
    this.editModal.update(m => ({ ...m, name }));
  }

  async saveEdit(): Promise<void> {
    const modal = this.editModal();
    const workspace = modal.data;
    const name = modal.name.trim();
    if (!workspace || name.length < 2) return;

    this.editModal.update(m => ({ ...m, loading: true }));
    const success = await this.workspaceStore.updateWorkspace(workspace.id, { name });

    if (success) {
      this.closeEditModal();
      this.showToast('Workspace actualizado');
    } else {
      this.editModal.update(m => ({ ...m, loading: false }));
    }
  }

  closeDeleteModal(): void {
    this.deleteModal.set(initialModalState());
  }

  async confirmDelete(): Promise<void> {
    const workspace = this.deleteModal().data;
    if (!workspace) return;

    this.deleteModal.update(m => ({ ...m, loading: true }));
    const success = await this.workspaceStore.deleteWorkspace(workspace.id);

    if (success) {
      this.closeDeleteModal();
      this.showToast('Workspace eliminado');
    } else {
      this.deleteModal.update(m => ({ ...m, loading: false }));
    }
  }

  private showToast(message: string): void {
    if (this.toastTimer) clearTimeout(this.toastTimer);
    this.toastMessage.set(message);
    this.toastVisible.set(true);
    this.toastTimer = setTimeout(() => this.toastVisible.set(false), 2000);
  }
}
