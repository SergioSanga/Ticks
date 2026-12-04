import { ResponsiveSidebarComponent } from '../../../../shared/components/responsive-sidebar/responsive-sidebar.component';
import {
  ChangeDetectionStrategy,
  Component,
  Injector,
  OnInit,
  OnDestroy,
  afterNextRender,
  computed,
  effect,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { Router, ActivatedRoute, ParamMap } from '@angular/router';
import { firstValueFrom, Subscription } from 'rxjs';
import { WorkspaceRailComponent } from '../../../workspace/components/workspace-rail/workspace-rail.component';
import { ChannelSidebarComponent } from '../../components/channel-sidebar/channel-sidebar.component';
import { ChatHeaderComponent } from '../../components/chat-header/chat-header.component';
import { MessageListComponent } from '../../components/message-list/message-list.component';
import {
  ComposerSubmit,
  MessageComposerComponent,
} from '../../components/message-composer/message-composer.component';
import { ThreadPanelComponent } from '../../components/thread-panel/thread-panel.component';
import { PinnedMessagesPanelComponent } from '../../components/pinned-messages-panel/pinned-messages-panel.component';
import { MessageSearchComponent } from '../../components/message-search/message-search.component';
import {
  MemberProfile,
  MemberProfilePanelComponent,
} from '../../components/member-profile-panel/member-profile-panel.component';
import { ChannelDetailsPanelComponent } from '../../../channels/components/channel-details-panel/channel-details-panel.component';
import { UnreadSummaryComponent } from '../../components/unread-summary/unread-summary.component';
import { ButtonComponent } from '../../../../shared/components/button/button.component';
import { ModalComponent } from '../../../../shared/components/modal/modal.component';
import { ToastComponent } from '../../../../shared/components/toast/toast.component';
import { TaskModalComponent } from '../../../tasks/components/task-modal/task-modal.component';
import { TaskDetailAsideComponent } from '../../../tasks/components/task-detail-aside/task-detail-aside.component';
import { UserHeaderComponent } from '../../../../shared/components/user-header/user-header.component';
import { TasksStore } from '../../../tasks/store/tasks.store';
import type { CreateTaskDto, UpdateTaskDto } from '../../../tasks/services/tasks.service';
import type { Task } from '../../../tasks/models/task.model';
import { ChannelsService, WorkspaceMemberDto } from '../../../channels/services/channels.service';
import { ChannelDetailsTab, ChannelMemberDetail } from '../../../channels/models/channel.model';
import { resolveChannelMembers } from '../../../channels/utils/member-resolver';
import { RAIL_ITEMS } from '../../../workspace/data/rail-nav';
import { ChannelSection, ChatHeaderAction, ChatMessage } from '../../models/chat-view.model';
import {
  AvatarColor,
  MemberAvatar,
  RailDestination,
} from '../../../workspace/models/chat-view.model';
import { MessageStore } from '../../store/message.store';
import { WorkspaceStore } from '../../../workspace/store/workspace.store';
import { AuthStore } from '../../../auth/store/auth.store';
import { PresenceService } from '../../../../core/services/presence.service';
import { BreakpointService } from '../../../../core/services/breakpoint.service';
import { FULL_ROUTES } from '../../../../core/constants';
import { TextUtils, assignColor } from '../../../../utils';
import { toErrorMessage } from '../../../channels/utils/api-error.util';
import { ChannelsStore } from '../../../channels/store/channels.store';
import { Channel } from '../../../channels/models/channel.model';
import { Workspace } from '../../../../models';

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

const OLDER_SCROLL_THRESHOLD = 200;
const NEWER_SCROLL_THRESHOLD = 100;
const SCROLL_SUPPRESS_MS = 1000;

const toDateInputValue = (date: Date): string => {
  const pad = (value: number): string => String(value).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
};

interface HistoryAnchor {
  readonly channelId: string | null;
  readonly scrollHeight: number;
  readonly scrollTop: number;
}

@Component({
  selector: 'app-chat',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '(document:visibilitychange)': 'onVisibilityChange()',
  },
  imports: [
    ResponsiveSidebarComponent,
    WorkspaceRailComponent,
    ChannelSidebarComponent,
    ChatHeaderComponent,
    MessageListComponent,
    MessageComposerComponent,
    ThreadPanelComponent,
    PinnedMessagesPanelComponent,
    MessageSearchComponent,
    MemberProfilePanelComponent,
    ChannelDetailsPanelComponent,
    UnreadSummaryComponent,
    ButtonComponent,
    ModalComponent,
    ToastComponent,
    TaskModalComponent,
    TaskDetailAsideComponent,
    UserHeaderComponent,
  ],
  templateUrl: './chat.component.html',
  styleUrl: './chat.component.scss',
})
export class ChatComponent implements OnInit, OnDestroy {
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  protected readonly workspaceStore = inject(WorkspaceStore);
  private readonly authStore = inject(AuthStore);
  private readonly channelsService = inject(ChannelsService);
  private readonly channelsStore = inject(ChannelsStore);
  private readonly presenceService = inject(PresenceService);

  protected readonly store = inject(MessageStore);
  private readonly breakpoint = inject(BreakpointService);
  private readonly messageListRef = viewChild(MessageListComponent);
  protected readonly showSearch = signal(false);
  protected readonly readTimes = computed(() => Object.values(this.store.readState()));
  protected readonly isChannelConversation = computed(() => {
    const id = this.store.activeChannelId();
    return !!id && !this.store.directChannels().some(channel => channel.id === id);
  });
  protected readonly showDetails = signal(false);
  protected readonly detailsTab = signal<ChannelDetailsTab>(ChannelDetailsTab.About);
  protected readonly showSidebar = signal(false);
  protected readonly isMobile = computed(() => this.breakpoint.isMobile());
  protected readonly channelMembers = signal<readonly ChannelMemberDetail[]>([]);
  protected readonly isMembersLoading = signal(false);

  protected readonly addMemberModalOpen = signal(false);
  protected readonly addMemberSearchQuery = signal('');
  protected readonly selectedMemberIds = signal<Set<string>>(new Set());
  protected readonly addMemberModalLoading = signal(false);
  protected readonly dmModalOpen = signal(false);
  protected readonly dmSearchQuery = signal('');
  protected readonly channelSidebarSearchQuery = signal('');
  protected readonly profileMember = signal<MemberProfile | null>(null);
  private readonly workspaceMembers = signal<readonly WorkspaceMemberDto[]>([]);

  protected readonly leaveModalOpen = signal(false);
  protected readonly leaveModalLoading = signal(false);
  protected readonly leaveModalError = signal<string | null>(null);
  protected readonly deleteModalOpen = signal(false);
  protected readonly deleteModalLoading = signal(false);
  protected readonly deleteModalError = signal<string | null>(null);

  protected readonly deleteMessageTarget = signal<ChatMessage | null>(null);
  protected readonly deleteMessageModalLoading = signal(false);
  protected readonly deleteMessageModalError = signal<string | null>(null);

  protected readonly createModal = signal<ModalState<Channel>>(initialModalState());

  protected readonly taskModalOpen = signal(false);
  protected readonly taskModalMode = signal<'create' | 'edit'>('create');
  protected readonly taskModalTask = signal<Task | null>(null);
  protected readonly taskModalChannelId = signal<string | null>(null);
  protected readonly taskModalMessageId = signal<string | null>(null);
  protected readonly taskModalInitialDescription = signal<string | null>(null);
  protected readonly taskModalInitialChannelName = signal<string | null>(null);
  protected readonly taskModalMessageAuthorId = signal<string | null>(null);
  private readonly tasksStore = inject(TasksStore);
  protected readonly tasksStoreRef = this.tasksStore;
  protected readonly taskDetailOpen = signal(false);
  protected readonly taskDetailTask = signal<Task | null>(null);

  protected readonly taskByMessageId = computed(() => {
    const map = new Map<string, Task>();
    for (const t of this.tasksStore.tasks()) {
      if (t.messageId) map.set(t.messageId, t);
    }
    return map;
  });

  protected readonly toastVisible = signal(false);
  protected readonly toastMessage = signal('');
  protected readonly showScrollDown = signal(false);

  protected readonly jumpModalOpen = signal(false);
  protected readonly jumpDate = signal('');
  protected readonly jumpLoading = signal(false);
  protected readonly jumpModalError = signal<string | null>(null);

  private newerSuppressUntil = 0;
  private olderSuppressUntil = 0;
  private olderAnchor: HistoryAnchor | null = null;
  private pendingFillChannelId: string | null = null;
  private lastFillAttemptId: string | null = null;
  private dateLandedChannelId: string | null = null;
  private readonly injector = inject(Injector);
  private toastTimer: ReturnType<typeof setTimeout> | null = null;
  private queryParamSub: Subscription | null = null;
  private lastAutoScrolledChannelId: string | null = null;
  private autoScrollTimer: ReturnType<typeof setTimeout> | null = null;

  private readonly autoScrollEffect = effect(() => {
    const loading = this.store.isLoading();
    const channelId = this.store.activeChannelId();
    const messages = this.store.messages();
    if (loading || !channelId || !messages.length) return;
    if (this.lastAutoScrolledChannelId === channelId) return;
    this.lastAutoScrolledChannelId = channelId;

    const params = this.route.snapshot.queryParamMap;
    if (params.has('messageId') || params.has('threadId')) return;

    afterNextRender(() => this.scrollToBottom(), { injector: this.injector });
    this.autoScrollTimer = setTimeout(() => this.scrollToBottom(), 300);
  });

  private readonly olderHistoryEffect = effect(() => {
    const loading = this.store.isLoadingOlder();
    const channelId = this.store.activeChannelId();
    if (loading) return;
    const anchor = this.olderAnchor;
    const fillChannelId = this.pendingFillChannelId;
    if (!anchor && !fillChannelId) return;
    const validAnchor = anchor && anchor.channelId === channelId ? anchor : null;
    const validFill = fillChannelId === channelId;
    if (anchor && !validAnchor) this.olderAnchor = null;
    if (fillChannelId && !validFill) this.pendingFillChannelId = null;
    if (!validAnchor && !validFill) return;
    afterNextRender(
      () => {
        if (validAnchor && this.olderAnchor === validAnchor) {
          const el = this.scrollHost();
          if (el) {
            el.scrollTop = validAnchor.scrollTop + (el.scrollHeight - validAnchor.scrollHeight);
          }
          this.olderAnchor = null;
        } else if (validFill && this.pendingFillChannelId === fillChannelId) {
          this.pendingFillChannelId = null;
          this.scrollToBottom();
        }
      },
      { injector: this.injector }
    );
  });

  private readonly fillViewportEffect = effect(() => {
    const messages = this.store.messages();
    const loading = this.store.isLoadingOlder();
    const hasMore = this.store.hasMoreOlder();
    const channelId = this.store.activeChannelId();
    if (!channelId || loading || !hasMore || messages.length === 0) return;
    afterNextRender(() => this.maybeFillViewport(channelId), { injector: this.injector });
  });

  protected readonly railItems = RAIL_ITEMS;
  protected readonly activeRail = RailDestination.Channels;

  protected readonly workspace = computed(() => {
    const ws = this.workspaceStore.selectedWorkspace();
    const name = ws?.name ?? '';
    return {
      name,
      initial: name.trim().charAt(0).toUpperCase() || 'W',
      memberCount: ws?.memberCount ?? 0,
    };
  });

  protected readonly profile = computed<MemberAvatar>(() => {
    const user = this.authStore.user();
    return {
      initials: TextUtils.initialsOf(user?.name ?? ''),
      color: AvatarColor.Blurple,
    };
  });

  protected readonly currentUserId = computed(() => this.authStore.user()?.id ?? '');

  protected readonly profileStatus = this.presenceService.currentStatus;

  protected readonly sections = computed<readonly ChannelSection[]>(() => {
    const query = this.channelSidebarSearchQuery().toLowerCase();
    const channels = this.store.channels().filter(ch => ch.isJoined);
    const unread = this.store.unreadCounts();
    const filtered = query
      ? channels.filter(ch => ch.name.toLowerCase().includes(query))
      : channels;
    return [
      {
        title: 'Canales',
        channels: filtered.map(ch => ({
          id: ch.id,
          name: ch.name,
          isPrivate: ch.isPrivate,
          unreadCount: unread[ch.id],
        })),
      },
    ];
  });

  protected readonly filteredDirectMessages = computed(() => {
    const query = this.channelSidebarSearchQuery().toLowerCase();
    const unread = this.store.unreadCounts();
    const dms = this.store.directMessages().map(dm => ({ ...dm, unreadCount: unread[dm.id] }));
    return query ? dms.filter(dm => dm.name.toLowerCase().includes(query)) : dms;
  });

  async ngOnInit(): Promise<void> {
    this.store.resetChat();
    await this.workspaceStore.loadWorkspaces();
    const targetWorkspaceId = this.route.snapshot.queryParamMap.get('workspaceId');
    if (targetWorkspaceId && !this.selectWorkspaceById(targetWorkspaceId)) {
      await this.router.navigate([FULL_ROUTES.WORKSPACE_LIST]);
      return;
    }
    const wsId = this.workspaceStore.selectedWorkspace()?.id;
    if (!wsId) {
      await this.router.navigate([FULL_ROUTES.WORKSPACE_LIST]);
      return;
    }
    await this.store.loadChannels();
    await this.store.loadDirectMessages();
    void this.tasksStore.loadTasks('ALL');

    this.queryParamSub = this.route.queryParamMap.subscribe(params => {
      void this.handleQueryParams(params);
    });
  }

  private searchNavigationKey: string | null = null;

  private selectWorkspaceById(workspaceId: string): boolean {
    if (this.workspaceStore.selectedWorkspace()?.id === workspaceId) return true;
    const workspace = this.workspaceStore.workspaces().find(item => item.id === workspaceId);
    if (!workspace) return false;
    this.workspaceStore.setSelectedWorkspace(workspace);
    return true;
  }

  private async activateQueryWorkspace(workspaceId: string | null): Promise<boolean> {
    if (!workspaceId || this.workspaceStore.selectedWorkspace()?.id === workspaceId) return true;
    if (!this.selectWorkspaceById(workspaceId)) return false;
    this.store.resetChat();
    await this.store.loadChannels();
    await this.store.loadDirectMessages();
    return true;
  }

  private async handleQueryParams(params: ParamMap): Promise<void> {
    if (['q', 'channel', 'from', 'to', 'author'].some(key => params.has(key))) {
      this.showSearch.set(true);
    }
    const channelId = params.get('channelId');
    const conversationId = params.get('conversationId');
    const messageId = params.get('messageId');
    const workspaceId = params.get('workspaceId');
    const threadId = params.get('threadId');
    const replyId = params.get('replyId');
    const navigationKey = JSON.stringify([
      workspaceId,
      channelId,
      conversationId,
      messageId,
      threadId,
      replyId,
    ]);
    if (this.searchNavigationKey === navigationKey) return;
    this.searchNavigationKey = navigationKey;

    if (!(await this.activateQueryWorkspace(workspaceId))) return;

    if (conversationId) {
      const directConversation = this.store.directChannels().some(c => c.id === conversationId);
      if (directConversation) {
        await this.store.selectDirectMessage(conversationId);
      } else {
        const channel = this.store.channels().find(c => c.id === conversationId);
        if (channel) await this.store.selectChannel(channel);
      }
    } else if (channelId) {
      const channel = this.store.channels().find(c => c.id === channelId);
      if (channel) {
        await this.store.selectChannel(channel);
      }
    } else {
      const firstJoined = this.store.channels().find(ch => ch.isJoined);
      if (firstJoined) {
        await this.store.selectChannel(firstJoined);
      }
    }

    if (threadId) {
      await this.store.openThreadById(threadId, replyId);
    } else if (messageId) {
      void this.scrollToMessage(messageId);
    }
  }

  protected onSend(submit: ComposerSubmit): void {
    void this.store.sendMessage(submit.content, submit.fileItemIds).then(() => {
      afterNextRender(() => this.scrollToBottom(), { injector: this.injector });
      void this.store.markConversationRead();
    });
  }

  private scrollHost(): HTMLElement | undefined {
    return this.messageListRef()?.element.nativeElement;
  }

  protected scrollToBottom(): void {
    const el = this.scrollHost();
    if (el) {
      el.scrollTop = el.scrollHeight;
    }
    this.dateLandedChannelId = null;
    this.showScrollDown.set(false);
  }

  protected scrollToTop(): void {
    const el = this.scrollHost();
    if (el) {
      el.scrollTop = 0;
    }
    this.showScrollDown.set(true);
  }

  protected onMessageListScroll(event: Event): void {
    const el = event.target as HTMLElement;
    const distanceFromBottom = el.scrollHeight - el.scrollTop - el.clientHeight;
    this.showScrollDown.set(distanceFromBottom > 100);
    this.store.setViewingLatest(distanceFromBottom <= NEWER_SCROLL_THRESHOLD);

    if (
      el.scrollTop <= OLDER_SCROLL_THRESHOLD &&
      this.store.hasMoreOlder() &&
      !this.store.isLoadingOlder() &&
      Date.now() >= this.olderSuppressUntil
    ) {
      this.requestOlder(el);
    }
    if (
      distanceFromBottom <= NEWER_SCROLL_THRESHOLD &&
      this.store.hasMoreNewer() &&
      !this.store.isLoadingNewer() &&
      Date.now() >= this.newerSuppressUntil
    ) {
      void this.store.loadNewerMessages();
    }
    if (
      distanceFromBottom <= NEWER_SCROLL_THRESHOLD &&
      Date.now() >= this.olderSuppressUntil &&
      Date.now() >= this.newerSuppressUntil
    ) {
      void this.store.markConversationRead();
    }
  }

  protected onVisibilityChange(): void {
    if (document.visibilityState === 'visible' && !this.showScrollDown()) {
      void this.store.markConversationRead();
    }
  }

  protected goToFirstUnread(messageId: string): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { messageId },
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
  }

  private requestOlder(el: HTMLElement): void {
    if (this.store.isLoadingOlder()) return;
    const anchor: HistoryAnchor = this.olderAnchor ?? {
      channelId: this.store.activeChannelId(),
      scrollHeight: el.scrollHeight,
      scrollTop: el.scrollTop,
    };
    this.olderAnchor = anchor;
    void this.store.loadOlderMessages().then(started => {
      if (!started && this.olderAnchor === anchor) {
        this.olderAnchor = null;
      }
    });
  }

  private maybeFillViewport(channelId: string): void {
    if (channelId !== this.store.activeChannelId()) return;
    if (this.store.isLoadingOlder() || !this.store.hasMoreOlder()) return;
    const el = this.scrollHost();
    if (!el || el.scrollHeight > el.clientHeight) return;
    const oldestId = this.store.messages()[0]?.id ?? null;
    if (!oldestId || oldestId === this.lastFillAttemptId) return;
    this.lastFillAttemptId = oldestId;
    if (this.dateLandedChannelId && this.dateLandedChannelId === channelId) {
      this.requestOlder(el);
      return;
    }
    this.pendingFillChannelId = channelId;
    void this.store.loadOlderMessages().then(started => {
      if (!started && this.pendingFillChannelId === channelId) {
        this.pendingFillChannelId = null;
      }
    });
  }

  protected async onEditRequested(event: { messageId: string; content: string }): Promise<void> {
    const ok = await this.store.editMessage(event.messageId, event.content);
    if (!ok) {
      this.showToast(this.store.error() ?? 'No se pudo editar el mensaje');
    }
  }

  protected onDeleteRequested(message: ChatMessage): void {
    this.deleteMessageTarget.set(message);
    this.deleteMessageModalError.set(null);
  }

  protected closeDeleteMessageModal(): void {
    this.deleteMessageTarget.set(null);
    this.deleteMessageModalError.set(null);
  }

  protected async confirmDeleteMessage(): Promise<void> {
    const message = this.deleteMessageTarget();
    if (!message || this.deleteMessageModalLoading()) return;

    this.deleteMessageModalLoading.set(true);
    const ok = await this.store.deleteMessage(message.id, message.parentId ?? null);
    this.deleteMessageModalLoading.set(false);
    if (ok) {
      this.closeDeleteMessageModal();
      this.showToast('Mensaje eliminado');
    } else {
      this.deleteMessageModalError.set(this.store.error() ?? 'No se pudo eliminar el mensaje');
    }
  }

  protected closeSidebar(): void {
    this.showSidebar.set(false);
  }

  protected onSelectChannel(channelId: string): void {
    const channel = this.store.channels().find(c => c.id === channelId);
    if (channel) {
      void this.store.selectChannel(channel);
      if (this.isMobile()) {
        this.closeSidebar();
      }
    }
  }

  protected onSelectDirectMessage(conversationId: string): void {
    void this.store.selectDirectMessage(conversationId);
    if (this.isMobile()) {
      this.closeSidebar();
    }
  }

  protected onChannelSidebarSearchChanged(value: string): void {
    this.channelSidebarSearchQuery.set(value);
  }

  protected onWorkspaceSelected(workspace: Workspace): void {
    if (workspace.id === this.workspaceStore.selectedWorkspace()?.id) return;
    this.workspaceStore.setSelectedWorkspace(workspace);
    this.store.resetChat();
    void this.store.loadChannels();
    void this.store.loadDirectMessages();
    this.showToast(`Trabajando en ${workspace.name}`);
  }

  protected onAddChannel(): void {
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

  protected closeCreateModal(): void {
    this.createModal.set(initialModalState());
  }

  protected onCreateNameInput(event: Event): void {
    const name = (event.target as HTMLInputElement).value;
    this.createModal.update(m => ({ ...m, name }));
  }

  protected onCreateDescriptionInput(event: Event): void {
    const description = (event.target as HTMLInputElement).value;
    this.createModal.update(m => ({ ...m, description }));
  }

  protected onCreatePrivateToggle(): void {
    this.createModal.update(m => ({ ...m, isPrivate: !m.isPrivate }));
  }

  async confirmCreateChannel(): Promise<void> {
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

  protected readonly isProfileSelf = computed(
    () => this.profileMember()?.userId === this.currentUserId()
  );

  protected readonly canPinActiveDm = computed(() => {
    const activeId = this.store.activeChannelId();
    return !!activeId && this.store.directChannels().some(c => c.id === activeId);
  });

  protected readonly isActiveDmPinned = computed(() => {
    const activeId = this.store.activeChannelId();
    return this.store.directMessages().find(dm => dm.id === activeId)?.pinned ?? false;
  });

  protected readonly isProfileBlocked = computed(
    () =>
      !!this.profileMember() && this.store.blockedUserIds().includes(this.profileMember()!.userId)
  );

  protected async onPinToggled(pinned: boolean): Promise<void> {
    const activeId = this.store.activeChannelId();
    if (!activeId) return;
    const ok = await this.store.setDirectPinned(activeId, pinned);
    if (!ok) {
      this.showToast(this.store.error() ?? 'No se pudo fijar la conversación');
    }
  }

  protected async onAuthorClick(userId: string): Promise<void> {
    const wsId = this.workspaceStore.selectedWorkspace()?.id;
    if (!wsId) return;
    if (this.workspaceMembers().length === 0) {
      try {
        const members = await firstValueFrom(this.channelsService.getWorkspaceMembers(wsId));
        this.workspaceMembers.set(members);
      } catch {
        return;
      }
    }
    const member = this.workspaceMembers().find(m => m.userId === userId);
    if (!member) return;
    this.profileMember.set({
      userId: member.userId,
      name: member.name,
      username: member.username,
      roleName: member.roleName,
      isActive: member.isActive,
      createdAt: member.createdAt,
      initials: TextUtils.initialsOf(member.name),
      color: assignColor(member.userId),
    });
    void this.store.refreshBlockStatus(userId);
  }

  protected async onBlockToggled(blocked: boolean): Promise<void> {
    const member = this.profileMember();
    if (!member || this.isProfileSelf()) return;
    const ok = await this.store.setBlocked(member.userId, blocked);
    if (!ok) {
      this.showToast(this.store.error() ?? 'No se pudo actualizar el bloqueo');
    } else {
      this.showToast(blocked ? 'Usuario bloqueado' : 'Usuario desbloqueado');
    }
  }

  protected closeProfilePanel(): void {
    this.profileMember.set(null);
  }

  protected onProfileDm(userId: string): void {
    this.closeProfilePanel();
    void this.store.startDirectMessage(userId);
  }

  protected onOpenThread(message: ChatMessage): void {
    void this.store.openThread(message);
  }

  protected onCloseThread(): void {
    this.store.closeThread();
  }

  protected onSendReply(submit: ComposerSubmit): void {
    void this.store.sendReply(submit.content, submit.fileItemIds);
  }

  protected onHeaderAction(action: string): void {
    if (action === ChatHeaderAction.Pins && this.isChannelConversation()) {
      this.store.closeThread();
      this.store.openPins();
    } else if (action === ChatHeaderAction.Tasks) {
      const workspaceId = this.workspaceStore.selectedWorkspace()?.id;
      const conversationId = this.store.activeChannelId();
      if (!workspaceId || !conversationId) return;
      void this.router.navigate([FULL_ROUTES.TASKS], {
        queryParams: {
          workspaceId,
          channelId: this.isChannelConversation() ? conversationId : null,
          conversationId: this.isChannelConversation() ? null : conversationId,
          fromChat: 'true',
        },
      });
    } else if (action === ChatHeaderAction.Summarize) {
      this.store.openConversationSummary();
    } else if (action === ChatHeaderAction.Search) {
      this.showSearch.set(true);
    } else if (action === ChatHeaderAction.JumpToDate) {
      this.openJumpModal();
    } else if (action === ChatHeaderAction.Info) {
      this.detailsTab.set(ChannelDetailsTab.About);
      this.openDetailsPanel();
    } else if (action === ChatHeaderAction.Members) {
      this.detailsTab.set(ChannelDetailsTab.Members);
      this.openDetailsPanel();
    } else if (action === ChatHeaderAction.Profile) {
      void this.router.navigate([FULL_ROUTES.PROFILE]);
    } else if (action === ChatHeaderAction.Settings) {
      void this.router.navigate([FULL_ROUTES.SETTINGS]);
    }
  }

  protected onCloseDetails(): void {
    this.showDetails.set(false);
    this.channelMembers.set([]);
    this.workspaceMembers.set([]);
  }

  protected onPanelLeave(): void {
    this.showDetails.set(false);
    this.channelMembers.set([]);
    this.leaveModalOpen.set(true);
    this.leaveModalError.set(null);
  }

  protected onPanelDelete(): void {
    this.showDetails.set(false);
    this.channelMembers.set([]);
    this.deleteModalOpen.set(true);
    this.deleteModalError.set(null);
  }

  protected closeLeaveModal(): void {
    this.leaveModalOpen.set(false);
    this.leaveModalError.set(null);
  }

  protected closeDeleteModal(): void {
    this.deleteModalOpen.set(false);
    this.deleteModalError.set(null);
  }

  protected async confirmLeave(): Promise<void> {
    const channel = this.store.activeChannel();
    const wsId = this.workspaceStore.selectedWorkspace()?.id;
    if (!channel || !wsId) return;

    this.leaveModalLoading.set(true);
    try {
      await firstValueFrom(this.channelsService.leaveChannel(wsId, channel.id));
      this.leaveModalOpen.set(false);
      this.leaveModalError.set(null);
      this.showToast('Has salido del canal');
      void this.store.loadChannels();
    } catch (error) {
      this.leaveModalError.set(toErrorMessage(error));
    } finally {
      this.leaveModalLoading.set(false);
    }
  }

  protected async confirmDelete(): Promise<void> {
    const channel = this.store.activeChannel();
    const wsId = this.workspaceStore.selectedWorkspace()?.id;
    if (!channel || !wsId) return;

    this.deleteModalLoading.set(true);
    try {
      await firstValueFrom(this.channelsService.deleteChannel(wsId, channel.id));
      this.deleteModalOpen.set(false);
      this.deleteModalError.set(null);
      this.showToast('Canal eliminado');
      void this.store.loadChannels();
    } catch (error) {
      this.deleteModalError.set(toErrorMessage(error));
    } finally {
      this.deleteModalLoading.set(false);
    }
  }

  protected readonly filteredWorkspaceMembers = computed(() => {
    const query = this.addMemberSearchQuery().toLowerCase();
    const currentMemberIds = new Set(this.channelMembers().map(m => m.userId));
    let available = this.workspaceMembers().filter(m => !currentMemberIds.has(m.userId));
    if (query) {
      available = available.filter(
        m => m.name.toLowerCase().includes(query) || m.username.toLowerCase().includes(query)
      );
    }
    return available.map(m => ({
      userId: m.userId,
      name: m.name,
      username: m.username,
      initials: TextUtils.initialsOf(m.name),
      color: assignColor(m.userId),
    }));
  });

  protected onPanelAddMember(): void {
    const wsId = this.workspaceStore.selectedWorkspace()?.id;
    if (!wsId) return;
    this.showDetails.set(false);
    this.addMemberModalOpen.set(true);
    this.addMemberSearchQuery.set('');
    this.selectedMemberIds.set(new Set());
    void firstValueFrom(this.channelsService.getWorkspaceMembers(wsId)).then(members => {
      this.workspaceMembers.set(members);
    });
  }

  protected onNewDirectMessage(): void {
    const wsId = this.workspaceStore.selectedWorkspace()?.id;
    if (!wsId) return;
    this.dmModalOpen.set(true);
    this.dmSearchQuery.set('');
    void firstValueFrom(this.channelsService.getWorkspaceMembers(wsId)).then(members => {
      this.workspaceMembers.set(members);
    });
  }

  protected closeDmModal(): void {
    this.dmModalOpen.set(false);
  }

  protected onDmSearch(event: Event): void {
    this.dmSearchQuery.set((event.target as HTMLInputElement).value);
  }

  protected async onDmMemberClick(userId: string): Promise<void> {
    this.dmModalOpen.set(false);
    const ok = await this.store.startDirectMessage(userId);
    if (!ok) {
      this.showToast(this.store.error() ?? 'No se pudo iniciar la conversación');
    }
  }

  protected readonly filteredDmMembers = computed(() => {
    const me = this.currentUserId();
    const query = this.dmSearchQuery().toLowerCase();
    let available = this.workspaceMembers().filter(m => m.userId !== me);
    if (query) {
      available = available.filter(
        m => m.name.toLowerCase().includes(query) || m.username.toLowerCase().includes(query)
      );
    }
    return available.map(m => ({
      userId: m.userId,
      name: m.name,
      username: m.username,
      initials: TextUtils.initialsOf(m.name),
      color: assignColor(m.userId),
    }));
  });

  protected closeAddMemberModal(): void {
    this.addMemberModalOpen.set(false);
  }

  protected onAddMemberSearch(event: Event): void {
    this.addMemberSearchQuery.set((event.target as HTMLInputElement).value);
  }

  protected toggleMemberSelection(userId: string): void {
    this.selectedMemberIds.update(ids => {
      const next = new Set(ids);
      if (next.has(userId)) {
        next.delete(userId);
      } else {
        next.add(userId);
      }
      return next;
    });
  }

  protected async confirmAddMembers(): Promise<void> {
    const channel = this.store.activeChannel();
    const wsId = this.workspaceStore.selectedWorkspace()?.id;
    const memberIds = Array.from(this.selectedMemberIds());
    if (!channel || !wsId || memberIds.length === 0) return;

    this.addMemberModalLoading.set(true);
    try {
      await firstValueFrom(this.channelsService.addMembers(wsId, channel.id, { memberIds }));
      this.addMemberModalLoading.set(false);
      this.addMemberModalOpen.set(false);
      this.openDetailsPanel();
    } catch {
      this.addMemberModalLoading.set(false);
    }
  }

  private openDetailsPanel(): void {
    const channel = this.store.activeChannel();
    if (!channel) return;
    this.showDetails.set(true);
    this.channelMembers.set([]);
    this.isMembersLoading.set(true);
    const wsId = this.workspaceStore.selectedWorkspace()?.id ?? '';
    if (!wsId) {
      this.isMembersLoading.set(false);
      return;
    }
    Promise.all([
      firstValueFrom(this.channelsService.getChannelMembers(wsId, channel.id)),
      firstValueFrom(this.channelsService.getWorkspaceMembers(wsId)),
    ])
      .then(([channelMembers, workspaceMembers]) => {
        const resolved = resolveChannelMembers(channelMembers, workspaceMembers);
        this.channelMembers.set(resolved);
        this.isMembersLoading.set(false);
      })
      .catch(() => {
        this.isMembersLoading.set(false);
      });
  }

  protected onCloseSearch(): void {
    this.showSearch.set(false);
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { q: null, channel: null, from: null, to: null, author: null },
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
  }

  protected async onResultClicked(messageId: string, conversationId: string): Promise<void> {
    if (this.isMobile()) this.onCloseSearch();
    if (conversationId !== this.store.activeChannelId()) {
      const channel = this.store.channels().find(c => c.id === conversationId);
      if (channel) {
        await this.store.selectChannel(channel);
      } else {
        await this.store.selectDirectMessage(conversationId);
      }
    }
    void this.scrollToMessage(messageId);
  }

  protected async onPinnedMessageSelected(message: ChatMessage): Promise<void> {
    this.store.closePins();
    if (!message.parentId && this.store.messages().some(item => item.id === message.id)) {
      await this.scrollToMessage(message.id);
    } else {
      await this.store.openThreadById(
        message.parentId ?? message.id,
        message.parentId ? message.id : null
      );
    }
  }

  private async scrollToMessage(messageId: string): Promise<void> {
    await new Promise(resolve => setTimeout(resolve, 100));
    const element = document.querySelector(`[data-message-id="${messageId}"]`);
    element?.scrollIntoView({ behavior: 'smooth', block: 'center' });
  }

  protected openProfile(): void {
    void this.router.navigate([FULL_ROUTES.PROFILE]);
  }

  protected onCreateTaskFromMessage(message: ChatMessage): void {
    this.taskModalMode.set('create');
    this.taskModalTask.set(null);
    this.taskModalChannelId.set(this.store.activeChannelId());
    this.taskModalMessageId.set(message.id);
    this.taskModalInitialDescription.set(message.body.trim());
    this.taskModalInitialChannelName.set(
      this.store.activeChannelName() || this.store.activeChannel()?.name || null
    );
    this.taskModalMessageAuthorId.set(message.author.userId ?? null);
    this.taskModalOpen.set(true);
  }

  protected onEditTaskFromDetail(task: Task): void {
    this.taskDetailOpen.set(false);
    this.taskModalMode.set('edit');
    this.taskModalTask.set(task);
    this.taskModalChannelId.set(task.channelId ?? null);
    this.taskModalMessageId.set(task.messageId ?? null);
    this.taskModalInitialDescription.set(null);
    this.taskModalInitialChannelName.set(null);
    this.taskModalMessageAuthorId.set(null);
    this.taskModalOpen.set(true);
  }

  protected closeTaskModal(): void {
    this.taskModalOpen.set(false);
    this.taskModalChannelId.set(null);
    this.taskModalMessageId.set(null);
    this.taskModalInitialDescription.set(null);
    this.taskModalInitialChannelName.set(null);
    this.taskModalMessageAuthorId.set(null);
    this.taskModalTask.set(null);
  }

  protected async onConfirmTaskFromMessage(dto: CreateTaskDto | UpdateTaskDto): Promise<void> {
    if (this.taskModalMode() === 'edit' && this.taskModalTask()) {
      const task = this.taskModalTask()!;
      const ok = await this.tasksStore.updateTask(task.id, dto as UpdateTaskDto);
      if (ok) {
        this.closeTaskModal();
        this.showToast('Tarea actualizada');
      } else {
        this.showToast(this.tasksStore.error() ?? 'No se pudo actualizar la tarea');
      }
      return;
    }
    const rawAssignees = (dto as CreateTaskDto).assigneeIds;
    const fallbackAssignee = this.taskModalMessageAuthorId();
    const assigneeIds =
      rawAssignees && rawAssignees.length > 0
        ? rawAssignees
        : fallbackAssignee
          ? [fallbackAssignee]
          : [];
    const merged: CreateTaskDto = {
      ...(dto as CreateTaskDto),
      assigneeIds,
      channelId: (dto as CreateTaskDto).channelId ?? this.taskModalChannelId(),
      messageId: (dto as CreateTaskDto).messageId ?? this.taskModalMessageId(),
    };
    const ok = await this.tasksStore.createTask(merged);
    if (ok) {
      this.closeTaskModal();
      this.showToast('Tarea creada');
    } else {
      this.showToast(this.tasksStore.error() ?? 'No se pudo crear la tarea');
    }
  }

  protected onOpenTaskDetail(task: Task): void {
    this.taskDetailTask.set(task);
    this.taskDetailOpen.set(true);
  }

  protected onCloseTaskDetail(): void {
    this.taskDetailOpen.set(false);
  }

  protected openJumpModal(): void {
    if (!this.store.activeChannelId()) return;
    if (!this.jumpDate()) {
      this.jumpDate.set(toDateInputValue(new Date()));
    }
    this.jumpModalError.set(null);
    this.jumpModalOpen.set(true);
  }

  protected closeJumpModal(): void {
    this.jumpModalOpen.set(false);
    this.jumpModalError.set(null);
  }

  protected onJumpDateChange(event: Event): void {
    this.jumpDate.set((event.target as HTMLInputElement).value);
  }

  protected async confirmJumpToDate(): Promise<void> {
    const date = this.jumpDate();
    if (!date || this.jumpLoading()) return;
    this.jumpLoading.set(true);
    this.jumpModalError.set(null);
    const ok = await this.store.jumpToDate(date);
    this.jumpLoading.set(false);
    if (!ok) {
      this.jumpModalError.set(this.store.error() ?? 'No hay mensajes en esa fecha');
      return;
    }
    this.jumpModalOpen.set(false);
    this.newerSuppressUntil = Date.now() + SCROLL_SUPPRESS_MS;
    this.olderSuppressUntil = Date.now() + SCROLL_SUPPRESS_MS;
    this.dateLandedChannelId = this.store.activeChannelId();
    afterNextRender(() => this.scrollToTop(), { injector: this.injector });
  }

  protected onLoadNewer(): void {
    this.newerSuppressUntil = 0;
    void this.store.loadNewerMessages();
  }

  protected async onReturnToLatest(): Promise<void> {
    const ok = await this.store.returnToLatest();
    if (ok) {
      this.newerSuppressUntil = 0;
      afterNextRender(() => this.scrollToBottom(), { injector: this.injector });
    }
  }

  private showToast(message: string): void {
    if (this.toastTimer) clearTimeout(this.toastTimer);
    this.toastMessage.set(message);
    this.toastVisible.set(true);
    this.toastTimer = setTimeout(() => this.toastVisible.set(false), 2000);
  }

  ngOnDestroy(): void {
    if (this.toastTimer) clearTimeout(this.toastTimer);
    if (this.autoScrollTimer) clearTimeout(this.autoScrollTimer);
    this.queryParamSub?.unsubscribe();
    this.store.disconnectRealtime();
  }
}
