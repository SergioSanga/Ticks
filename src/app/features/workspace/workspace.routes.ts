import { Routes } from '@angular/router';
import { ROUTES } from '../../core/constants';

export const WORKSPACE_ROUTES: Routes = [
  {
    path: '',
    redirectTo: ROUTES.WORKSPACE.LIST,
    pathMatch: 'full',
  },
  {
    path: ROUTES.WORKSPACE.LIST,
    loadComponent: () =>
      import('./pages/workspace-list/workspace-list.component').then(m => m.WorkspaceListComponent),
  },
  {
    path: ROUTES.WORKSPACE.CREATE,
    loadComponent: () =>
      import('./pages/create-workspace/create-workspace.component').then(
        m => m.CreateWorkspaceComponent
      ),
  },
  {
    path: ROUTES.WORKSPACE.SELECT,
    loadComponent: () =>
      import('./pages/select/workspace-select.component').then(m => m.WorkspaceSelectComponent),
  },
  {
    path: ROUTES.WORKSPACE.JOIN,
    pathMatch: 'full',
    loadComponent: () => import('./pages/join/join.component').then(m => m.JoinComponent),
  },
  {
    path: `${ROUTES.WORKSPACE.JOIN}/:code`,
    loadComponent: () => import('./pages/join/join.component').then(m => m.JoinComponent),
  },
  {
    path: ROUTES.WORKSPACE.CHAT,
    loadComponent: () => import('./pages/chat/chat.component').then(m => m.ChatComponent),
  },
];
