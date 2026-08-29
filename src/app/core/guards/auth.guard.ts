import { inject } from '@angular/core';
import { Router, CanActivateFn } from '@angular/router';
import { STORAGE_KEYS, FULL_ROUTES } from '../constants';

// DEV ONLY: permite entrar sin login mientras el backend no esta disponible.
// Activar en la consola del browser: localStorage.setItem('dev_bypass_auth', '1')
// Desactivar: localStorage.removeItem('dev_bypass_auth')
const DEV_BYPASS_KEY = 'dev_bypass_auth';

export const authGuard: CanActivateFn = () => {
  const router = inject(Router);
  const token = localStorage.getItem(STORAGE_KEYS.AUTH_TOKEN);

  if (token || localStorage.getItem(DEV_BYPASS_KEY) === '1') {
    return true;
  }

  router.navigate([FULL_ROUTES.LOGIN]);
  return false;
};
