import { Routes } from '@angular/router';
import { ROUTES } from './core/constants';
import { authGuard } from './core/guards/auth.guard';
import { welcomeGuard } from './core/guards/welcome.guard';

export const routes: Routes = [
  {
    path: '',
    redirectTo: `${ROUTES.AUTH.ROOT}/${ROUTES.AUTH.LOGIN}`,
    pathMatch: 'full',
  },
  {
    path: `${ROUTES.AUTH.ROOT}/${ROUTES.AUTH.CHANGE_PASSWORD}`,
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/auth/pages/change-password/change-password.component').then(
        m => m.ChangePasswordComponent
      ),
  },
  {
    path: ROUTES.AUTH.ROOT,
    loadComponent: () =>
      import('./layouts/auth-layout/auth-layout.component').then(m => m.AuthLayoutComponent),
    loadChildren: () => import('./features/auth/auth.routes').then(m => m.AUTH_ROUTES),
  },
  {
    path: ROUTES.WELCOME,
    canActivate: [authGuard, welcomeGuard],
    loadComponent: () =>
      import('./features/workspace/pages/welcome/welcome.component').then(m => m.WelcomeComponent),
  },
  {
    path: ROUTES.PROFILE,
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/profile/pages/profile/profile.component').then(m => m.ProfileComponent),
  },
  {
    path: ROUTES.NOTIFICATIONS.ROOT,
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/notifications/pages/notifications/notifications.component').then(
        m => m.NotificationsComponent
      ),
  },
  {
    path: `${ROUTES.SETTINGS}/${ROUTES.SETTINGS_NOTIFICATIONS}`,
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/settings/pages/notification-settings/notification-settings.component').then(
        m => m.NotificationSettingsComponent
      ),
  },
  {
    path: ROUTES.SETTINGS,
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/settings/pages/settings/settings.component').then(
        m => m.SettingsComponent
      ),
  },
  {
    path: ROUTES.WORKSPACE.ROOT,
    canActivate: [authGuard],
    loadChildren: () =>
      import('./features/workspace/workspace.routes').then(m => m.WORKSPACE_ROUTES),
  },
  {
    path: ROUTES.MESSAGE.ROOT,
    canActivate: [authGuard],
    loadChildren: () => import('./features/message/message.routes').then(m => m.MESSAGE_ROUTES),
  },
  {
    path: ROUTES.CHANNELS.ROOT,
    canActivate: [authGuard],
    loadChildren: () => import('./features/channels/channels.routes').then(m => m.CHANNELS_ROUTES),
  },
  {
    path: ROUTES.TASKS.ROOT,
    canActivate: [authGuard],
    loadChildren: () => import('./features/tasks/tasks.routes').then(m => m.TASKS_ROUTES),
  },
  {
    path: ROUTES.FILES.ROOT,
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/files/pages/files/files.component').then(m => m.FilesComponent),
  },
];
