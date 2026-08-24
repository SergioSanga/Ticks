import { Injectable, inject } from '@angular/core';
import { Router } from '@angular/router';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { catchError, delay, exhaustMap, map, of, tap } from 'rxjs';
import { AuthService } from '../../features/auth/services/auth.service';
import { AuthActions } from '../actions/auth.actions';
import { FULL_ROUTES } from '../../core/constants';

@Injectable()
export class AuthEffects {
  private readonly actions$ = inject(Actions);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  login$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AuthActions.login),
      exhaustMap(({ request }) =>
        this.authService.login(request).pipe(
          map(response => AuthActions.loginSuccess({ response })),
          catchError(error =>
            of(AuthActions.loginFailure({ error: error.error?.message ?? error.message }))
          )
        )
      )
    )
  );

  register$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AuthActions.register),
      exhaustMap(({ request }) =>
        this.authService.register(request).pipe(
          map(user => AuthActions.registerSuccess({ user })),
          catchError(error =>
            of(AuthActions.registerFailure({ error: error.error?.message ?? error.message }))
          )
        )
      )
    )
  );

  logout$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AuthActions.logout),
      exhaustMap(() =>
        this.authService.logout().pipe(
          map(() => AuthActions.logoutSuccess()),
          catchError(() => of(AuthActions.logoutSuccess()))
        )
      )
    )
  );

  refreshToken$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AuthActions.refreshToken),
      exhaustMap(() =>
        this.authService.refreshToken().pipe(
          map(response => AuthActions.refreshTokenSuccess({ response })),
          catchError(error =>
            of(AuthActions.refreshTokenFailure({ error: error.error?.message ?? error.message }))
          )
        )
      )
    )
  );

  loginSuccess$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(AuthActions.loginSuccess, AuthActions.socialLoginSuccess),
        tap(() => this.router.navigate([FULL_ROUTES.WORKSPACE_CHAT]))
      ),
    { dispatch: false }
  );

  registerSuccess$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(AuthActions.registerSuccess),
        tap(() => this.router.navigate([FULL_ROUTES.LOGIN]))
      ),
    { dispatch: false }
  );

  logoutSuccess$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(AuthActions.logoutSuccess),
        tap(() => this.router.navigate([FULL_ROUTES.LOGIN]))
      ),
    { dispatch: false }
  );

  forgotPassword$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AuthActions.forgotPassword),
      exhaustMap(({ request }) =>
        this.authService.forgotPassword(request).pipe(
          map(response =>
            AuthActions.forgotPasswordSuccess({
              challengeToken: response.challengeToken ?? '',
            })
          ),
          catchError(error =>
            of(AuthActions.forgotPasswordFailure({ error: error.error?.message ?? error.message }))
          )
        )
      )
    )
  );

  verifyResetCode$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AuthActions.verifyResetCode),
      exhaustMap(({ request }) =>
        this.authService.verifyResetCode(request).pipe(
          map(() => AuthActions.verifyResetCodeSuccess()),
          catchError(error =>
            of(AuthActions.verifyResetCodeFailure({ error: error.error?.message ?? error.message }))
          )
        )
      )
    )
  );

  resetPassword$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AuthActions.resetPassword),
      exhaustMap(({ request }) =>
        this.authService.resetPassword(request).pipe(
          map(() => AuthActions.resetPasswordSuccess()),
          catchError(error =>
            of(AuthActions.resetPasswordFailure({ error: error.error?.message ?? error.message }))
          )
        )
      )
    )
  );

  changePassword$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AuthActions.changePassword),
      exhaustMap(({ request }) =>
        this.authService.changePassword(request).pipe(
          map(() => AuthActions.changePasswordSuccess()),
          catchError(error =>
            of(AuthActions.changePasswordFailure({ error: error.error?.message ?? error.message }))
          )
        )
      )
    )
  );

  resetPasswordSuccess$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(AuthActions.resetPasswordSuccess),
        delay(2000),
        tap(() => this.router.navigate([FULL_ROUTES.LOGIN]))
      ),
    { dispatch: false }
  );
}
