import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { Router } from '@angular/router';
import { AuthStore } from '../../../auth/store/auth.store';
import { WorkspaceStore } from '../../../workspace/store/workspace.store';
import { ChannelsStore } from '../../store/channels.store';
import { ROUTES } from '../../../../core/constants';
import { ChannelFilterSidebarComponent } from '../../components/channel-filter-sidebar/channel-filter-sidebar.component';
import { FilterOption } from '../../components/channel-filter-sidebar/channel-filter-sidebar.component';
import { Channel, ChannelFilter } from '../../models/channel.model';
import { ButtonComponent } from '../../../../shared/components/button/button.component';
import { ModalComponent } from '../../../../shared/components/modal/modal.component';
import { ToastComponent } from '../../../../shared/components/toast/toast.component';
import { WorkspaceRailComponent } from '../../../workspace/components/workspace-rail/workspace-rail.component';
import { RailDestination } from '../../../workspace/models/chat-view.model';
import { AvatarColor } from '../../../workspace/models/chat-view.model';
import { RAIL_ITEMS } from '../../../workspace/data/rail-nav';

interface ModalState<T> {
  open: boolean;
  data: T | null;
  name: string;
  description: string;
  isPrivate: boolean;
  loading: boolean;
  error: string | null;
}

const initialModalState = <T>(): ModalState<T> => ({
  open: false,
  data: null,
  name: '',
  description: '',
  isPrivate: false,
  loading: false,
  error: null,
});

@Component({
  selector: 'app-channels-management',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    ChannelFilterSidebarComponent,
    ButtonComponent,
    ModalComponent,
    ToastComponent,
    WorkspaceRailComponent,
  ],
  templateUrl: './channels-management.component.html',
  styleUrl: './channels-management.component.scss',
})
export class ChannelsManagementComponent implements OnInit {
  private readonly authStore = inject(AuthStore);
  private readonly workspaceStore = inject(WorkspaceStore);
  private readonly router = inject(Router);
  readonly channelsStore = inject(ChannelsStore);
  private readonly destroyRef = inject(DestroyRef);

  readonly createModal = signal<ModalState<Channel>>(initialModalState());
  readonly editModal = signal<ModalState<Channel>>(initialModalState());
  readonly deleteModal = signal<ModalState<Channel>>(initialModalState());
  readonly leaveModal = signal<ModalState<Channel>>(initialModalState());

  readonly toastVisible = signal(false);
  readonly toastMessage = signal('');
  private toastTimer: ReturnType<typeof setTimeout> | null = null;

  constructor() {
    this.destroyRef.onDestroy(() => {
      if (this.toastTimer) clearTimeout(this.toastTimer);
    });
  }

  readonly railItems = RAIL_ITEMS;
  readonly activeRail = RailDestination.Channels;

  readonly railWorkspace = computed(() => {
    const ws = this.workspaceStore.selectedWorkspace();
    const name = ws?.name ?? '';
    const initial = name.trim().charAt(0).toUpperCase() || '?';
    return { name, initial, memberCount: ws?.memberCount ?? 0 };
  });

  readonly profile = computed(() => {
    const user = this.authStore.user();
    const name = user?.name ?? '';
    const initials = name
      .split(' ')
      .map(p => p.charAt(0).toUpperCase())
      .slice(0, 2)
      .join('');
    return { initials, color: AvatarColor.Blurple };
  });

  readonly userName = computed(() => this.authStore.user()?.name ?? '');

  readonly filters = computed<FilterOption[]>(() => {
    const counts = this.channelsStore.channelCounts();
    return [
      { id: 'all', label: 'Todos los canales', icon: 'hash', count: counts.all },
      { id: 'favorites', label: 'Favoritos', icon: 'star', count: counts.favorites },
      { id: 'joined', label: 'Mis canales', icon: 'check', count: counts.joined },
      { id: 'public', label: 'Públicos', icon: 'hash', count: counts.public },
      { id: 'private', label: 'Privados', icon: 'lock', count: counts.private },
    ];
  });

  async ngOnInit(): Promise<void> {
    await this.workspaceStore.loadWorkspaces();

    if (!this.workspaceStore.selectedWorkspace()) {
      const workspaces = this.workspaceStore.workspaces();
      if (workspaces.length === 1) {
        await this.workspaceStore.selectWorkspace(workspaces[0]);
      } else if (workspaces.length > 1) {
        await this.router.navigate(['/', ROUTES.WORKSPACE.ROOT, ROUTES.WORKSPACE.SELECT]);
        return;
      } else {
        await this.router.navigate(['/', ROUTES.WORKSPACE.ROOT, ROUTES.WORKSPACE.CREATE]);
        return;
      }
    }

    const workspaceId = this.workspaceStore.selectedWorkspace()?.id;
    if (workspaceId) {
      void this.channelsStore.loadChannels(workspaceId);
    }
  }

  onFilterSelected(filter: ChannelFilter): void {
    this.channelsStore.setFilter(filter);
  }

  onSearchChanged(query: string): void {
    this.channelsStore.setSearchQuery(query);
  }

  onLogout(): void {
    void this.authStore.logout();
  }

  openCreateModal(): void {
    this.createModal.set({
      open: true,
      data: null,
      name: '',
      description: '',
      isPrivate: false,
      loading: false,
      error: null,
    });
  }

  closeCreateModal(): void {
    this.createModal.set(initialModalState());
  }

  onCreateNameInput(event: Event): void {
    const name = (event.target as HTMLInputElement).value;
    this.createModal.update(m => ({ ...m, name }));
  }

  onCreateDescriptionInput(event: Event): void {
    const description = (event.target as HTMLInputElement).value;
    this.createModal.update(m => ({ ...m, description }));
  }

  onCreatePrivateToggle(): void {
    this.createModal.update(m => ({ ...m, isPrivate: !m.isPrivate }));
  }

  async confirmCreate(): Promise<void> {
    const { name, description, isPrivate } = this.createModal();
    if (name.trim().length < 2) return;

    this.createModal.update(m => ({ ...m, loading: true, error: null }));
    const workspaceId = this.workspaceStore.selectedWorkspace()?.id ?? '';
    const success = await this.channelsStore.createChannel(workspaceId, {
      name: name.trim(),
      description: description.trim(),
      visibility: isPrivate ? 'PRIVATE' : 'PUBLIC',
    });

    if (success) {
      this.closeCreateModal();
      this.showToast('Canal creado');
    } else {
      this.createModal.update(m => ({ ...m, loading: false, error: this.channelsStore.error() }));
    }
  }

  onEditChannel(channel: Channel): void {
    this.editModal.set({
      open: true,
      data: channel,
      name: channel.name,
      description: channel.description,
      isPrivate: channel.isPrivate,
      loading: false,
      error: null,
    });
  }

  closeEditModal(): void {
    this.editModal.set(initialModalState());
  }

  onEditNameInput(event: Event): void {
    const name = (event.target as HTMLInputElement).value;
    this.editModal.update(m => ({ ...m, name }));
  }

  onEditDescriptionInput(event: Event): void {
    const description = (event.target as HTMLInputElement).value;
    this.editModal.update(m => ({ ...m, description }));
  }

  onEditPrivateToggle(): void {
    this.editModal.update(m => ({ ...m, isPrivate: !m.isPrivate }));
  }

  async saveEdit(): Promise<void> {
    const modal = this.editModal();
    const channel = modal.data;
    const name = modal.name.trim();
    if (!channel || name.length < 2) return;

    this.editModal.update(m => ({ ...m, loading: true }));
    const workspaceId = this.workspaceStore.selectedWorkspace()?.id ?? '';
    const success = await this.channelsStore.updateChannel(workspaceId, channel.id, {
      name,
      description: modal.description.trim(),
      visibility: modal.isPrivate ? 'PRIVATE' : 'PUBLIC',
    });

    if (success) {
      this.closeEditModal();
      this.showToast('Canal actualizado');
    } else {
      this.editModal.update(m => ({ ...m, loading: false }));
    }
  }

  onLeaveChannel(channel: Channel): void {
    this.leaveModal.set({
      open: true,
      data: channel,
      name: '',
      description: '',
      isPrivate: false,
      loading: false,
      error: null,
    });
  }

  closeLeaveModal(): void {
    this.leaveModal.set(initialModalState());
  }

  async confirmLeave(): Promise<void> {
    const channel = this.leaveModal().data;
    if (!channel) return;

    this.leaveModal.update(m => ({ ...m, loading: true }));
    const workspaceId = this.workspaceStore.selectedWorkspace()?.id ?? '';
    const success = await this.channelsStore.leaveChannel(workspaceId, channel.id);

    if (success) {
      this.closeLeaveModal();
      this.showToast('Has salido del canal');
    } else {
      this.leaveModal.update(m => ({ ...m, loading: false }));
    }
  }

  onDeleteChannel(channel: Channel): void {
    this.deleteModal.set({
      open: true,
      data: channel,
      name: '',
      description: '',
      isPrivate: false,
      loading: false,
      error: null,
    });
  }

  closeDeleteModal(): void {
    this.deleteModal.set(initialModalState());
  }

  async confirmDelete(): Promise<void> {
    const channel = this.deleteModal().data;
    if (!channel) return;

    this.deleteModal.update(m => ({ ...m, loading: true }));
    const workspaceId = this.workspaceStore.selectedWorkspace()?.id ?? '';
    const success = await this.channelsStore.deleteChannel(workspaceId, channel.id);

    if (success) {
      this.closeDeleteModal();
      this.showToast('Canal eliminado');
    } else {
      this.deleteModal.update(m => ({ ...m, loading: false }));
    }
  }

  onJoinChannel(channel: Channel): void {
    const workspaceId = this.workspaceStore.selectedWorkspace()?.id ?? '';
    void this.channelsStore.joinChannel(workspaceId, channel.id);
  }

  onToggleFavorite(channel: Channel): void {
    const workspaceId = this.workspaceStore.selectedWorkspace()?.id ?? '';
    if (!workspaceId || !channel.isJoined) return;
    void this.channelsStore.setFavorite(workspaceId, channel.id, !channel.isFavorite);
  }

  private showToast(message: string): void {
    if (this.toastTimer) clearTimeout(this.toastTimer);
    this.toastMessage.set(message);
    this.toastVisible.set(true);
    this.toastTimer = setTimeout(() => this.toastVisible.set(false), 2000);
  }
}
