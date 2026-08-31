import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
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

  protected readonly primaryActions: readonly ChatHeaderActionItem[] = [
    { id: ChatHeaderAction.Call, icon: 'phone', label: 'Llamada' },
    { id: ChatHeaderAction.Video, icon: 'video', label: 'Videollamada' },
    { id: ChatHeaderAction.Pins, icon: 'pin', label: 'Fijados', badge: 2 },
    { id: ChatHeaderAction.Tasks, icon: 'tasks', label: 'Tareas', badge: 3 },
  ];

  protected readonly secondaryActions: readonly ChatHeaderActionItem[] = [
    { id: ChatHeaderAction.Search, icon: 'search', label: 'Buscar' },
    { id: ChatHeaderAction.Info, icon: 'info', label: 'Información' },
    { id: ChatHeaderAction.Profile, icon: 'user', label: 'Mi perfil' },
    { id: ChatHeaderAction.Settings, icon: 'settings', label: 'Configuración' },
    { id: ChatHeaderAction.More, icon: 'more', label: 'Más' },
  ];
}
