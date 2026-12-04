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
    path: ROUTES.AUTH.VERIFY_EMAIL,
    loadComponent: () =>
      import('./pages/email-verification/email-verification.component').then(
        m => m.EmailVerificationComponent
      ),
  },
  {
    path: ROUTES.AUTH.FORGOT_PASSWORD,
    loadComponent: () =>
      import('./pages/password-reset-stepper/password-reset-stepper.component').then(
        m => m.PasswordResetStepperComponent
      ),
  },
];
