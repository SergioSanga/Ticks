import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  afterNextRender,
  inject,
  output,
  viewChild,
} from '@angular/core';
import { MessageStore } from '../../store/message.store';
import { ChatMessage } from '../../models/chat-view.model';
import { AvatarComponent } from '../../../workspace/components/avatar/avatar.component';
import { MessageAttachmentsComponent } from '../message-attachments/message-attachments.component';

@Component({
  selector: 'app-pinned-messages-panel',
  standalone: true,
  imports: [AvatarComponent, MessageAttachmentsComponent],
  templateUrl: './pinned-messages-panel.component.html',
  styleUrl: './pinned-messages-panel.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PinnedMessagesPanelComponent {
  protected readonly store = inject(MessageStore);
  private readonly dialog = viewChild<ElementRef<HTMLDialogElement>>('dialog');
  readonly closed = output<void>();
  readonly messageSelected = output<ChatMessage>();

  constructor() {
    afterNextRender(() => this.dialog()?.nativeElement.showModal());
  }
}
