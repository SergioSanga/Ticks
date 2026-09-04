import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { ChatMessage } from '../../models/chat-view.model';
import {
  ComposerSubmit,
  MessageComposerComponent,
} from '../message-composer/message-composer.component';
import { MessageItemComponent } from '../message-item/message-item.component';

@Component({
  selector: 'app-thread-panel',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [MessageComposerComponent, MessageItemComponent],
  templateUrl: './thread-panel.component.html',
  styleUrl: './thread-panel.component.scss',
})
export class ThreadPanelComponent {
  readonly rootMessage = input.required<ChatMessage>();
  readonly replies = input.required<ChatMessage[]>();
  readonly channelName = input.required<string>();
  readonly currentUserId = input<string>('');
  readonly isFollowing = input<boolean | null>(null);
  readonly isFollowLoading = input<boolean>(false);
  readonly closed = output<void>();
  readonly replySent = output<ComposerSubmit>();
  readonly followToggled = output<void>();
  readonly editRequested = output<{ messageId: string; content: string }>();
}
