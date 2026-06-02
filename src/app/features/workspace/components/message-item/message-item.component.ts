import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { AvatarComponent } from '../avatar/avatar.component';
import { ChatMessage, MessageSegmentKind } from '../../models/chat-view.model';
import { parseMessageBody } from '../../utils/message-body.util';

@Component({
  selector: 'app-message-item',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [MatIconModule, AvatarComponent],
  templateUrl: './message-item.component.html',
  styleUrl: './message-item.component.scss',
  host: {
    class: 'message',
    '[class.message--self]': 'self()',
    '[class.message--grouped]': 'message().grouped',
  },
})
export class MessageItemComponent {
  readonly message = input.required<ChatMessage>();
  readonly self = input(false);

  protected readonly SegmentKind = MessageSegmentKind;
  protected readonly segments = computed(() => parseMessageBody(this.message().body));
}
