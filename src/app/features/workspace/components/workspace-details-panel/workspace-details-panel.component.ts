import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Workspace } from '../../../../models';
import { AvatarColor } from '../../models/chat-view.model';
import { WorkspaceMemberDto } from '../../services/workspace.service';
import { buildInviteUrl, formatMemberCountLabel } from '../../utils/join.utils';
import { TextUtils, assignColor } from '../../../../utils';
import { AvatarComponent } from '../avatar/avatar.component';

export enum WorkspaceDetailsTab {
  About = 'about',
  Members = 'members',
}

interface WorkspaceDetailsTabItem {
  readonly id: WorkspaceDetailsTab;
  readonly label: string;
}

@Component({
  selector: 'app-workspace-details-panel',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DatePipe, AvatarComponent],
  templateUrl: './workspace-details-panel.component.html',
  styleUrl: './workspace-details-panel.component.scss',
})
export class WorkspaceDetailsPanelComponent {
  readonly open = input(false);
  readonly workspace = input<Workspace | null>(null);
  readonly members = input<readonly WorkspaceMemberDto[]>([]);
  readonly isLoading = input(false);
  readonly loadError = input<string | null>(null);
  readonly currentUserId = input('');

  readonly closed = output<void>();
  readonly removeMemberRequested = output<WorkspaceMemberDto>();
  readonly copyInviteRequested = output<void>();
  readonly retryRequested = output<void>();

  readonly Tab = WorkspaceDetailsTab;
  readonly activeTab = signal<WorkspaceDetailsTab>(WorkspaceDetailsTab.About);
  readonly memberSearchQuery = signal('');
  readonly pendingRemove = signal<WorkspaceMemberDto | null>(null);

  readonly tabs: readonly WorkspaceDetailsTabItem[] = [
    { id: WorkspaceDetailsTab.About, label: 'Acerca de' },
    { id: WorkspaceDetailsTab.Members, label: 'Miembros' },
  ];

  readonly filteredMembers = computed(() => {
    const query = this.memberSearchQuery().trim().toLowerCase();
    const all = this.members();
    if (!query) return all;
    return all.filter(
      m => m.name.toLowerCase().includes(query) || (m.username ?? '').toLowerCase().includes(query)
    );
  });

  readonly adminMembers = computed(() =>
    this.filteredMembers().filter(m => m.roleName === 'OWNER' || m.roleName === 'ADMIN')
  );

  readonly regularMembers = computed(() =>
    this.filteredMembers().filter(m => m.roleName !== 'OWNER' && m.roleName !== 'ADMIN')
  );

  readonly memberTabLabel = computed(() => `Miembros ${this.members().length}`);

  readonly canManage = computed(() => {
    const workspace = this.workspace();
    if (!workspace) return false;
    if (workspace.ownerId === this.currentUserId()) return true;
    const me = this.members().find(m => m.userId === this.currentUserId());
    return me?.roleName === 'OWNER' || me?.roleName === 'ADMIN';
  });

  readonly inviteUrl = computed(() => buildInviteUrl(this.workspace()?.inviteCode ?? null));

  readonly memberCountLabel = computed(() => formatMemberCountLabel(this.workspace()?.memberCount));

  readonly ownerName = computed(() => {
    const ownerId = this.workspace()?.ownerId;
    if (!ownerId) return '';
    return this.members().find(m => m.userId === ownerId)?.name ?? '';
  });

  setTab(tab: WorkspaceDetailsTab): void {
    this.activeTab.set(tab);
  }

  onMemberSearch(event: Event): void {
    this.memberSearchQuery.set((event.target as HTMLInputElement).value);
  }

  isRemovable(member: WorkspaceMemberDto): boolean {
    return (
      this.canManage() &&
      !this.pendingRemove() &&
      member.roleName !== 'OWNER' &&
      member.userId !== this.currentUserId()
    );
  }

  startRemove(member: WorkspaceMemberDto): void {
    this.pendingRemove.set(member);
  }

  cancelRemove(): void {
    this.pendingRemove.set(null);
  }

  confirmRemove(): void {
    const member = this.pendingRemove();
    if (!member) return;
    this.pendingRemove.set(null);
    this.removeMemberRequested.emit(member);
  }

  onCopyInvite(): void {
    this.copyInviteRequested.emit();
  }

  onRetry(): void {
    this.retryRequested.emit();
  }

  onClose(): void {
    this.pendingRemove.set(null);
    this.activeTab.set(WorkspaceDetailsTab.About);
    this.memberSearchQuery.set('');
    this.closed.emit();
  }

  initialsOf(name: string): string {
    return TextUtils.initialsOf(name);
  }

  colorOf(userId: string): AvatarColor {
    return assignColor(userId);
  }

  getRoleLabel(roleName: string): string {
    switch (roleName) {
      case 'OWNER':
        return 'Propietario';
      case 'ADMIN':
        return 'Admin';
      default:
        return 'Miembro';
    }
  }
}
