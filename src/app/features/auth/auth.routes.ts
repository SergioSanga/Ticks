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
    loadComponent: () =>
      import('./pages/password-reset-stepper/password-reset-stepper.component').then(
        m => m.PasswordResetStepperComponent
      ),
  },
  {
    path: ROUTES.AUTH.CHANGE_PASSWORD,
    loadComponent: () =>
      import('./pages/change-password/change-password.component').then(
        m => m.ChangePasswordComponent
      ),
  },
];
