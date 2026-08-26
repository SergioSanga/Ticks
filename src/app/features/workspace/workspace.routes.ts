import { Routes } from '@angular/router';
import { ROUTES } from '../../core/constants';

export const WORKSPACE_ROUTES: Routes = [
  {
    path: '',
    redirectTo: ROUTES.WORKSPACE.CHAT,
    pathMatch: 'full',
  },
  {
    path: ROUTES.WORKSPACE.CREATE,
    loadComponent: () =>
      import('./pages/create-workspace/create-workspace.component').then(
        m => m.CreateWorkspaceComponent
      ),
  },
  {
    path: ROUTES.WORKSPACE.CHAT,
    loadComponent: () => import('./pages/chat/chat.component').then(m => m.ChatComponent),
  },
];
