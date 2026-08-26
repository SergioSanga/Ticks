import { Routes } from '@angular/router';
import { ROUTES } from './core/constants';
import { authGuard } from './core/guards/auth.guard';

export const routes: Routes = [
  {
    path: '',
    redirectTo: `${ROUTES.AUTH.ROOT}/${ROUTES.AUTH.LOGIN}`,
    pathMatch: 'full',
  },
  {
    path: ROUTES.AUTH.ROOT,
    loadComponent: () =>
      import('./layouts/auth-layout/auth-layout.component').then(m => m.AuthLayoutComponent),
    loadChildren: () => import('./features/auth/auth.routes').then(m => m.AUTH_ROUTES),
  },
  {
    path: ROUTES.WELCOME,
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/workspace/pages/welcome/welcome.component').then(m => m.WelcomeComponent),
  },
  {
    path: ROUTES.WORKSPACE.ROOT,
    canActivate: [authGuard],
    loadChildren: () =>
      import('./features/workspace/workspace.routes').then(m => m.WORKSPACE_ROUTES),
  },
];
