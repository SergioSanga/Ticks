import { FULL_ROUTES } from '../../../core/constants';
import { RailDestination, RailItem } from '../models/chat-view.model';

export const RAIL_ITEMS: readonly RailItem[] = [
  {
    id: RailDestination.Workspaces,
    icon: 'grid',
    label: 'Workspaces',
    route: FULL_ROUTES.WORKSPACE_LIST,
  },
  {
    id: RailDestination.DirectMessages,
    icon: 'dm',
    label: 'Mensajes',
    route: FULL_ROUTES.MESSAGES,
  },
  {
    id: RailDestination.Channels,
    icon: 'hash',
    label: 'Canales',
    route: FULL_ROUTES.CHANNELS_MANAGE,
  },
  {
    id: RailDestination.Tasks,
    icon: 'tasks',
    label: 'Tareas',
    route: FULL_ROUTES.TASKS,
  },
  {
    id: RailDestination.Files,
    icon: 'folder',
    label: 'Archivos',
    route: FULL_ROUTES.FILES,
  },
  {
    id: RailDestination.Notifications,
    icon: 'bell',
    label: 'Notificaciones',
    route: FULL_ROUTES.NOTIFICATIONS,
  },
];
