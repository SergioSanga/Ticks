import { HttpInterceptorFn, HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { FULL_ROUTES, STORAGE_KEYS } from '../constants';

export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const router = inject(Router);

  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      const hasAuthenticatedSession = Boolean(localStorage.getItem(STORAGE_KEYS.AUTH_TOKEN));

      if (error.status === 401 && hasAuthenticatedSession) {
        localStorage.removeItem(STORAGE_KEYS.AUTH_TOKEN);
        localStorage.removeItem(STORAGE_KEYS.REFRESH_TOKEN);
        router.navigate([FULL_ROUTES.LOGIN]);
      }

      return throwError(() => error);
    })
  );
};
