import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { WorkspaceRailComponent } from '../../components/workspace-rail/workspace-rail.component';
import { ChannelSidebarComponent } from '../../components/channel-sidebar/channel-sidebar.component';
import { ChatHeaderComponent } from '../../components/chat-header/chat-header.component';
import { MessageListComponent } from '../../components/message-list/message-list.component';
import { MessageComposerComponent } from '../../components/message-composer/message-composer.component';
import { AvatarColor, ChatHeaderAction, MemberAvatar } from '../../models/chat-view.model';
import { FULL_ROUTES } from '../../../../core/constants';
import { RAIL_ITEMS } from '../../data/rail-nav';
import {
  ACTIVE_CHANNEL_ID,
  ACTIVE_RAIL_DESTINATION,
  CHANNEL_HEADER,
  CHANNEL_SECTIONS,
  CHAT_GROUPS,
  CURRENT_USER_NAME,
  DIRECT_MESSAGES,
  WORKSPACE_SUMMARY,
} from '../../data/chat.mock';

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
  ],
  templateUrl: './chat.component.html',
  styleUrl: './chat.component.scss',
})
export class ChatComponent {
  private readonly router = inject(Router);

  protected readonly railItems = RAIL_ITEMS;
  protected readonly activeRail = ACTIVE_RAIL_DESTINATION;
  protected readonly workspace = WORKSPACE_SUMMARY;
  protected readonly sections = CHANNEL_SECTIONS;
  protected readonly directMessages = DIRECT_MESSAGES;
  protected readonly activeChannelId = ACTIVE_CHANNEL_ID;
  protected readonly channelHeader = CHANNEL_HEADER;
  protected readonly groups = CHAT_GROUPS;
  protected readonly currentUserName = CURRENT_USER_NAME;
  protected readonly typingUserName = 'Lucía';
  protected readonly profile: MemberAvatar = { initials: 'PG', color: AvatarColor.Blurple };

  protected onHeaderAction(action: string): void {
    if (action === ChatHeaderAction.Profile) {
      void this.router.navigate([FULL_ROUTES.PROFILE]);
    } else if (action === ChatHeaderAction.Settings) {
      void this.router.navigate([FULL_ROUTES.SETTINGS]);
    }
  }
}
