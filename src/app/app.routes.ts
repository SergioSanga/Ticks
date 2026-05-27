import { Routes } from '@angular/router';
import { ROUTES } from './core/constants';

export const routes: Routes = [
  {
    path: '',
    redirectTo: `${ROUTES.AUTH.ROOT}/${ROUTES.AUTH.LOGIN}`,
    pathMatch: 'full',
  },
  {
    path: ROUTES.AUTH.ROOT,
    loadComponent: () =>
      import('./layouts/auth-layout/auth-layout.component').then(
        (m) => m.AuthLayoutComponent
      ),
    children: [
      {
        path: '',
        redirectTo: ROUTES.AUTH.LOGIN,
        pathMatch: 'full',
      },
      {
        path: ROUTES.AUTH.LOGIN,
        loadComponent: () =>
          import('./features/auth/pages/login/login.component').then(
            (m) => m.LoginComponent
          ),
      },
    ],
  },
];
