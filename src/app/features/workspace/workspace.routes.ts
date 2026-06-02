import { Routes } from '@angular/router';
import { ROUTES } from '../../core/constants';

export const WORKSPACE_ROUTES: Routes = [
  {
    path: '',
    redirectTo: ROUTES.WORKSPACE.CHAT,
    pathMatch: 'full',
  },
  {
    path: ROUTES.WORKSPACE.CHAT,
    loadComponent: () =>
      import('./pages/chat/chat.component').then((m) => m.ChatComponent),
  },
];
