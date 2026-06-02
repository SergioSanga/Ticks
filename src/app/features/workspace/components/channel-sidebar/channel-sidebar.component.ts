import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { AvatarComponent } from '../avatar/avatar.component';
import { ChannelSection, DirectMessageItem, WorkspaceSummary } from '../../models/chat-view.model';

@Component({
  selector: 'app-channel-sidebar',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [MatIconModule, AvatarComponent],
  templateUrl: './channel-sidebar.component.html',
  styleUrl: './channel-sidebar.component.scss',
  host: { class: 'sidebar' },
})
export class ChannelSidebarComponent {
  readonly workspace = input.required<WorkspaceSummary>();
  readonly sections = input.required<readonly ChannelSection[]>();
  readonly directMessages = input.required<readonly DirectMessageItem[]>();
  readonly activeChannelId = input.required<string>();

  readonly selectChannel = output<string>();
  readonly selectDirectMessage = output<string>();
  readonly addChannel = output<void>();
  readonly addMember = output<void>();
}
