import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  inject,
  input,
  output,
} from '@angular/core';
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
  readonly element = inject(ElementRef<HTMLElement>);

  readonly groups = input.required<readonly ChatDateGroup[]>();
  readonly currentUserId = input.required<string>();
  readonly loadingOlder = input(false);
  readonly loading = input(false);
  readonly readTimes = input<readonly (string | null)[]>([]);
  readonly retrySend = output<string>();
  readonly discardFailed = output<string>();
  readonly threadOpen = output<ChatMessage>();
  readonly authorClick = output<string>();
  readonly editRequested = output<{ messageId: string; content: string }>();
  readonly deleteRequested = output<ChatMessage>();
  readonly createTask = output<ChatMessage>();
  readonly openTask = output<import('../../../tasks/models/task.model').Task>();
  readonly taskByMessageId = input<Map<string, import('../../../tasks/models/task.model').Task>>(
    new Map()
  );
}
