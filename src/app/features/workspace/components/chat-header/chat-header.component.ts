import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { AvatarComponent } from '../avatar/avatar.component';
import {
  ChannelHeader,
  ChatHeaderAction,
  ChatHeaderActionItem,
} from '../../models/chat-view.model';

@Component({
  selector: 'app-chat-header',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [MatIconModule, AvatarComponent],
  templateUrl: './chat-header.component.html',
  styleUrl: './chat-header.component.scss',
  host: { class: 'chat-header' },
})
export class ChatHeaderComponent {
  readonly channel = input.required<ChannelHeader>();
  readonly action = output<ChatHeaderAction>();

  protected readonly primaryActions: readonly ChatHeaderActionItem[] = [
    { id: ChatHeaderAction.Call, icon: 'call', label: 'Llamada' },
    { id: ChatHeaderAction.Video, icon: 'videocam', label: 'Videollamada' },
    { id: ChatHeaderAction.Pins, icon: 'push_pin', label: 'Fijados', badge: 2 },
    { id: ChatHeaderAction.Tasks, icon: 'task_alt', label: 'Tareas', badge: 3 },
  ];

  protected readonly secondaryActions: readonly ChatHeaderActionItem[] = [
    { id: ChatHeaderAction.Search, icon: 'search', label: 'Buscar' },
    { id: ChatHeaderAction.Info, icon: 'info', label: 'Información' },
    { id: ChatHeaderAction.More, icon: 'more_horiz', label: 'Más' },
  ];
}
