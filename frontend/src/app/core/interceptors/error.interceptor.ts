import { HttpInterceptorFn, HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, switchMap, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AuthService } from '../../features/auth/services/auth.service';
import { AuthStore } from '../../features/auth/store/auth.store';
import { FULL_ROUTES } from '../constants';
import { RETURN_URL_PARAM, toSafeReturnUrl } from '../return-url';
import { isApiRequest } from './auth.interceptor';
import { TokenRefreshService } from '../services/token-refresh.service';

export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const router = inject(Router);
  const authService = inject(AuthService);
  const authStore = inject(AuthStore);
  const tokenRefresh = inject(TokenRefreshService);
  const protectedMfaRoute = /^\/auth\/mfa\/(status|enable|disable|send-code)$/.test(
    req.url.slice(environment.apiUrl.length).split('?')[0]
  );

  const endSession = (): void => {
    const returnUrl = toSafeReturnUrl(router.url);
    authStore.clearSession();
    void router.navigate([FULL_ROUTES.LOGIN], {
      queryParams: returnUrl ? { [RETURN_URL_PARAM]: returnUrl } : {},
    });
  };

  const retryWithToken = (token: string) =>
    next(req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })).pipe(
      catchError((error: HttpErrorResponse) => {
        if (error.status === 401 && authService.getAccessToken() === token) endSession();
        return throwError(() => error);
      })
    );

  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      const accessToken = authService.getAccessToken();
      if (
        error.status !== 401 ||
        !isApiRequest(req.url) ||
        (req.url.startsWith(`${environment.apiUrl}/auth/`) && !protectedMfaRoute) ||
        !req.headers.has('Authorization') ||
        !accessToken
      ) {
        return throwError(() => error);
      }

      // Another request may have already renewed this session.
      if (req.headers.get('Authorization') !== `Bearer ${accessToken}`) {
        return retryWithToken(accessToken);
      }

      const refreshToken = authService.getRefreshToken();
      if (!refreshToken) {
        endSession();
        return throwError(() => error);
      }

      return tokenRefresh.refresh().pipe(
        catchError((refreshError: HttpErrorResponse) => {
          if (
            [400, 401, 403].includes(refreshError.status) &&
            authService.getRefreshToken() === refreshToken
          ) {
            endSession();
          }
          return throwError(() => refreshError);
        }),
        switchMap(token => retryWithToken(token))
      );
    })
  );
};
