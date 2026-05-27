import { inject } from '@angular/core';
import { Router, CanActivateFn } from '@angular/router';
import { STORAGE_KEYS, FULL_ROUTES } from '../constants';

export const authGuard: CanActivateFn = () => {
  const router = inject(Router);
  const token = localStorage.getItem(STORAGE_KEYS.AUTH_TOKEN);

  if (token) {
    return true;
  }

  router.navigate([FULL_ROUTES.LOGIN]);
  return false;
};
