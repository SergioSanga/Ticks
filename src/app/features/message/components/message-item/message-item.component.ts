import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { AvatarComponent } from '../../../workspace/components/avatar/avatar.component';
import { ChatMessage, MessageSegmentKind } from '../../models/chat-view.model';
import { parseMessageBody } from '../../utils/message-body.util';

@Component({
  selector: 'app-message-item',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [AvatarComponent],
  templateUrl: './message-item.component.html',
  styleUrl: './message-item.component.scss',
  host: {
    class: 'message',
    '[class.message--self]': 'self()',
    '[class.message--grouped]': 'message().grouped',
    '[attr.data-message-id]': 'message().id',
  },
})
export class MessageItemComponent {
  readonly message = input.required<ChatMessage>();
  readonly self = input(false);
  readonly threadOpen = output<ChatMessage>();

  protected readonly SegmentKind = MessageSegmentKind;
  protected readonly segments = computed(() => parseMessageBody(this.message().body));

  protected onOpenThread(): void {
    this.threadOpen.emit(this.message());
  }
}
