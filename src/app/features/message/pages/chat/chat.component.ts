import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  OnDestroy,
  computed,
  inject,
  signal,
} from '@angular/core';
import { Router } from '@angular/router';
import { WorkspaceRailComponent } from '../../../workspace/components/workspace-rail/workspace-rail.component';
import { ChannelSidebarComponent } from '../../components/channel-sidebar/channel-sidebar.component';
import { ChatHeaderComponent } from '../../components/chat-header/chat-header.component';
import { MessageListComponent } from '../../components/message-list/message-list.component';
import { MessageComposerComponent } from '../../components/message-composer/message-composer.component';
import { ThreadPanelComponent } from '../../components/thread-panel/thread-panel.component';
import { MessageSearchComponent } from '../../components/message-search/message-search.component';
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
import { FULL_ROUTES } from '../../../../core/constants';
import { TextUtils } from '../../../../utils';

@Component({
  selector: 'app-chat',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    WorkspaceRailComponent,
    ChannelSidebarComponent,
    ChatHeaderComponent,
    MessageListComponent,
    MessageComposerComponent,
    ThreadPanelComponent,
    MessageSearchComponent,
  ],
  templateUrl: './chat.component.html',
  styleUrl: './chat.component.scss',
})
export class ChatComponent implements OnInit, OnDestroy {
  private readonly router = inject(Router);
  private readonly workspaceStore = inject(WorkspaceStore);
  private readonly authStore = inject(AuthStore);

  protected readonly store = inject(MessageStore);
  protected readonly showSearch = signal(false);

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

  protected readonly currentUserName = computed(() => this.authStore.user()?.name ?? '');

  protected readonly sections = computed<readonly ChannelSection[]>(() => {
    const channels = this.store.channels();
    return [
      {
        title: 'Canales',
        channels: channels.map(ch => ({
          id: ch.id,
          name: ch.name,
          isPrivate: ch.isPrivate,
        })),
      },
    ];
  });

  async ngOnInit(): Promise<void> {
    await this.workspaceStore.loadWorkspaces();
    const wsId = this.workspaceStore.selectedWorkspace()?.id;
    if (!wsId) {
      await this.router.navigate([FULL_ROUTES.WORKSPACE_LIST]);
      return;
    }
    await this.store.loadChannels();
    if (this.store.channels().length > 0) {
      await this.store.selectChannel(this.store.channels()[0]);
    }
  }

  protected onSend(content: string): void {
    void this.store.sendMessage(content);
  }

  protected onSelectChannel(channelId: string): void {
    const channel = this.store.channels().find(c => c.id === channelId);
    if (channel) {
      void this.store.selectChannel(channel);
    }
  }

  protected onOpenThread(message: ChatMessage): void {
    void this.store.openThread(message);
  }

  protected onCloseThread(): void {
    this.store.closeThread();
  }

  protected onSendReply(content: string): void {
    void this.store.sendReply(content);
  }

  protected onHeaderAction(action: string): void {
    if (action === ChatHeaderAction.Search) {
      this.showSearch.set(true);
    } else if (action === ChatHeaderAction.Profile) {
      void this.router.navigate([FULL_ROUTES.PROFILE]);
    } else if (action === ChatHeaderAction.Settings) {
      void this.router.navigate([FULL_ROUTES.SETTINGS]);
    }
  }

  protected onCloseSearch(): void {
    this.showSearch.set(false);
  }

  protected onResultClicked(messageId: string, conversationId: string): void {
    this.showSearch.set(false);
    if (conversationId !== this.store.activeChannelId()) {
      const channel = this.store.channels().find(c => c.id === conversationId);
      if (channel) {
        void this.store.selectChannel(channel);
      }
    }
    void this.scrollToMessage(messageId);
  }

  private async scrollToMessage(messageId: string): Promise<void> {
    await new Promise(resolve => setTimeout(resolve, 100));
    const element = document.querySelector(`[data-message-id="${messageId}"]`);
    element?.scrollIntoView({ behavior: 'smooth', block: 'center' });
  }

  protected openProfile(): void {
    void this.router.navigate([FULL_ROUTES.PROFILE]);
  }

  ngOnDestroy(): void {
    this.store.disconnectRealtime();
  }
}
