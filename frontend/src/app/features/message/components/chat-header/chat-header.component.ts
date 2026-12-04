import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { AvatarComponent } from '../../../workspace/components/avatar/avatar.component';
import { HeaderComponent } from '../../../../shared/components/header';
import {
  ChannelHeader,
  ChatHeaderAction,
  ChatHeaderActionItem,
} from '../../models/chat-view.model';

@Component({
  selector: 'app-chat-header',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [AvatarComponent, HeaderComponent],
  templateUrl: './chat-header.component.html',
  styleUrl: './chat-header.component.scss',
  host: { class: 'chat-header' },
})
export class ChatHeaderComponent {
  readonly channel = input.required<ChannelHeader>();
  readonly action = output<ChatHeaderAction>();
  readonly pinnedCount = input(0);
  readonly showPins = input(true);
  readonly tasksEnabled = input(true);
  protected readonly tasksAction = ChatHeaderAction.Tasks;
  protected readonly membersAction = ChatHeaderAction.Members;

  protected readonly primaryActions = computed<readonly ChatHeaderActionItem[]>(() => [
    ...(this.showPins()
      ? [
          {
            id: ChatHeaderAction.Pins,
            icon: 'pin',
            label: `Fijados (${this.pinnedCount()})`,
            badge: this.pinnedCount(),
          },
        ]
      : []),
    { id: ChatHeaderAction.Tasks, icon: 'tasks', label: 'Tareas' },
  ]);

  protected readonly secondaryActions: readonly ChatHeaderActionItem[] = [
    { id: ChatHeaderAction.JumpToDate, icon: 'calendar', label: 'Ir a una fecha' },
    { id: ChatHeaderAction.Summarize, icon: 'list', label: 'Resumir conversación' },
    { id: ChatHeaderAction.Search, icon: 'search', label: 'Buscar' },
    { id: ChatHeaderAction.Info, icon: 'info', label: 'Información' },
    { id: ChatHeaderAction.More, icon: 'more', label: 'Más' },
  ];
}
