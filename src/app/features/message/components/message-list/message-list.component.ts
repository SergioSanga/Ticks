import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { MessageItemComponent } from '../message-item/message-item.component';
import { ChatDateGroup, ChatMessage } from '../../models/chat-view.model';

@Component({
  selector: 'app-message-list',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [MessageItemComponent],
  templateUrl: './message-list.component.html',
  styleUrl: './message-list.component.scss',
  host: { class: 'message-list' },
})
export class MessageListComponent {
  readonly groups = input.required<readonly ChatDateGroup[]>();
  readonly currentUserName = input.required<string>();
  readonly threadOpen = output<ChatMessage>();
}
