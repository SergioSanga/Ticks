import { HttpErrorResponse, HttpInterceptorFn, HttpRequest } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, switchMap, throwError } from 'rxjs';
import { API_ENDPOINTS, FULL_ROUTES } from '../constants';
import { AuthService } from '../../features/auth/services/auth.service';
import { TokenRefreshService } from '../services/token-refresh.service';

const UNAUTHORIZED = 401;

const PUBLIC_AUTH_ENDPOINTS: readonly string[] = [
  API_ENDPOINTS.AUTH.LOGIN,
  API_ENDPOINTS.AUTH.REGISTER,
  API_ENDPOINTS.AUTH.REFRESH,
  API_ENDPOINTS.AUTH.OAUTH2_GOOGLE,
  API_ENDPOINTS.AUTH.FORGOT_PASSWORD,
  API_ENDPOINTS.AUTH.VERIFY_RESET_CODE,
  API_ENDPOINTS.AUTH.RESET_PASSWORD,
];

const isPublicAuthRequest = (url: string): boolean =>
  PUBLIC_AUTH_ENDPOINTS.some(endpoint => url.includes(endpoint));

const withAccessToken = <T>(request: HttpRequest<T>, token: string): HttpRequest<T> =>
  request.clone({ setHeaders: { Authorization: `Bearer ${token}` } });

export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const router = inject(Router);
  const authService = inject(AuthService);
  const tokenRefresh = inject(TokenRefreshService);

  const endSession = (error: unknown) => {
    authService.clearTokens();
    void router.navigate([FULL_ROUTES.LOGIN]);
    return throwError(() => error);
  };

  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      if (error.status !== UNAUTHORIZED) {
        return throwError(() => error);
      }
      if (isPublicAuthRequest(req.url)) {
        return throwError(() => error);
      }

      return tokenRefresh.refresh().pipe(
        switchMap(token => next(withAccessToken(req, token))),
        catchError(endSession)
      );
    })
  );
};
