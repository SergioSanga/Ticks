import { Routes } from '@angular/router';
import { ROUTES } from '../../core/constants';

export const AUTH_ROUTES: Routes = [
  {
    path: '',
    redirectTo: ROUTES.AUTH.LOGIN,
    pathMatch: 'full',
  },
  {
    path: ROUTES.AUTH.LOGIN,
    loadComponent: () => import('./pages/login/login.component').then(m => m.LoginComponent),
  },
  {
    path: ROUTES.AUTH.FORGOT_PASSWORD,
    loadComponent: () => import('./pages/forgot-password/forgot-password.component').then(m => m.ForgotPasswordComponent),
  },
  {
    path: ROUTES.AUTH.RESET_PASSWORD,
    loadComponent: () => import('./pages/reset-password/reset-password.component').then(m => m.ResetPasswordComponent),
  },
];
