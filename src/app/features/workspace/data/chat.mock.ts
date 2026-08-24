import { UserStatus } from '../../../models';
import {
  AvatarColor,
  ChannelHeader,
  ChannelSection,
  ChatDateGroup,
  DirectMessageItem,
  RailDestination,
  RailItem,
  WorkspaceSummary,
} from '../models/chat-view.model';

export const RAIL_ITEMS: readonly RailItem[] = [
  { id: RailDestination.DirectMessages, icon: 'chat_bubble', label: 'Mensajes' },
  { id: RailDestination.Channels, icon: 'tag', label: 'Canales' },
  { id: RailDestination.Tasks, icon: 'task_alt', label: 'Tareas' },
  { id: RailDestination.Members, icon: 'group', label: 'Miembros' },
  { id: RailDestination.Files, icon: 'folder', label: 'Archivos' },
  { id: RailDestination.Notifications, icon: 'notifications', label: 'Notificaciones', badge: 4 },
  { id: RailDestination.Calendar, icon: 'calendar_today', label: 'Calendario' },
];

export const ACTIVE_RAIL_DESTINATION = RailDestination.Channels;

export const WORKSPACE_SUMMARY: WorkspaceSummary = {
  name: 'Syncro',
  initial: 'S',
  memberCount: 12,
};

export const CHANNEL_SECTIONS: readonly ChannelSection[] = [
  {
    title: 'Favoritos',
    channels: [
      { id: 'general', name: 'general', isPrivate: false },
      { id: 'diseno-ui', name: 'diseño-ui', isPrivate: false, unreadCount: 3 },
    ],
  },
  {
    title: 'Canales',
    channels: [
      { id: 'anuncios', name: 'anuncios', isPrivate: true, muted: true },
      { id: 'desarrollo', name: 'desarrollo', isPrivate: false, unreadCount: 12 },
      { id: 'diseno', name: 'diseño', isPrivate: false, muted: true },
      { id: 'marketing', name: 'marketing', isPrivate: false, unreadCount: 1 },
      { id: 'random', name: 'random', isPrivate: false, muted: true },
    ],
  },
];

export const DIRECT_MESSAGES: readonly DirectMessageItem[] = [
  {
    id: 'ana',
    name: 'Ana García',
    initials: 'AG',
    color: AvatarColor.Red,
    status: UserStatus.ONLINE,
    unreadCount: 2,
  },
  {
    id: 'carlos',
    name: 'Carlos M.',
    initials: 'CM',
    color: AvatarColor.Green,
    status: UserStatus.ONLINE,
  },
  {
    id: 'lucia',
    name: 'Lucía R.',
    initials: 'LR',
    color: AvatarColor.Amber,
    status: UserStatus.AWAY,
  },
];

export const ACTIVE_CHANNEL_ID = 'general';

export const CHANNEL_HEADER: ChannelHeader = {
  name: 'general',
  description: 'Canal del equipo · 22 miembros',
  memberCount: 22,
  isPrivate: false,
  members: [
    { initials: 'AG', color: AvatarColor.Red },
    { initials: 'CM', color: AvatarColor.Green },
    { initials: 'LR', color: AvatarColor.Amber },
  ],
};

export const CURRENT_USER_NAME = 'Pablo';

export const CHAT_GROUPS: readonly ChatDateGroup[] = [
  {
    id: 'today',
    label: 'Hoy · jueves 18 de abril',
    messages: [
      {
        id: 'm1',
        author: {
          name: 'Ana García',
          initials: 'AG',
          color: AvatarColor.Red,
          status: UserStatus.ONLINE,
        },
        time: '10:12',
        body: 'Hola equipo! Acabo de terminar los wireframes del dashboard. Los comparto ahora.',
        reactions: [
          { emoji: '👍', count: 4, reacted: true },
          { emoji: '🎉', count: 2, reacted: false },
        ],
      },
      {
        id: 'm2',
        author: {
          name: 'Ana García',
          initials: 'AG',
          color: AvatarColor.Red,
          status: UserStatus.ONLINE,
        },
        time: '10:13',
        grouped: true,
        body: '@equipo aquí están los archivos finales para revisar antes del sprint.',
        threadCount: 3,
      },
      {
        id: 'm3',
        author: {
          name: 'Carlos M.',
          initials: 'CM',
          color: AvatarColor.Green,
          status: UserStatus.ONLINE,
        },
        time: '10:24',
        body: 'Se ven increíbles **Ana**, ¿ya pasaron por revisión con el equipo de producto?',
      },
      {
        id: 'm4',
        author: {
          name: 'Pablo',
          initials: 'PG',
          color: AvatarColor.Blurple,
          status: UserStatus.ONLINE,
        },
        time: '10:31',
        body: 'Perfecto, lo reviso esta tarde y les confirmo por aquí 🙌',
        reactions: [{ emoji: '❤️', count: 1, reacted: false }],
      },
    ],
  },
];
