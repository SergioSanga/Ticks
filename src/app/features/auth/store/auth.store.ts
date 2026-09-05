import { DestroyRef, inject } from '@angular/core';
import { Router } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { patchState, signalStore, withMethods, withState } from '@ngrx/signals';
import { firstValueFrom, timer } from 'rxjs';
import { FULL_ROUTES, STORAGE_KEYS } from '../../../core/constants';
import {
  AuthResponse,
  ChangePasswordRequest,
  ForgotPasswordRequest,
  LoginRequest,
  RegisterRequest,
  ResendVerificationRequest,
  ResetPasswordRequest,
  UpdateStatusRequest,
  UpdateUsernameRequest,
  VerifyEmailRequest,
  VerifyResetCodeRequest,
  User,
  UserStatus,
} from '../../../models';
import { AuthService } from '../services/auth.service';

export interface AuthState {
  user: User | null;
  isAuthenticated: boolean;
  isLoading: boolean;
  error: string | null;
  challengeToken: string | null;
  pendingVerificationEmail: string | null;
}

export const initialAuthState: AuthState = {
  user: null,
  isAuthenticated: false,
  isLoading: false,
  error: null,
  challengeToken: null,
  pendingVerificationEmail: null,
};

const createInitialAuthState = (): AuthState => ({
  ...initialAuthState,
  pendingVerificationEmail: sessionStorage.getItem(STORAGE_KEYS.PENDING_VERIFICATION_EMAIL),
});

const CONNECTION_ERROR_MESSAGE =
  'No pudimos conectar con el servidor. Revisa tu conexión e inténtalo nuevamente.';

const toErrorMessage = (error: unknown): string => {
  if (!(error instanceof HttpErrorResponse)) {
    return String(error);
  }
  if (error.status === 0) {
    return CONNECTION_ERROR_MESSAGE;
  }
  return typeof error.error?.message === 'string' ? error.error.message : error.message;
};

const savePendingVerificationEmail = (email: string): void => {
  sessionStorage.setItem(STORAGE_KEYS.PENDING_VERIFICATION_EMAIL, email);
};

const clearPendingVerificationEmail = (): void => {
  sessionStorage.removeItem(STORAGE_KEYS.PENDING_VERIFICATION_EMAIL);
};

const mapAuthResponseToUser = (response: AuthResponse): User => ({
  id: response.userId,
  email: response.email,
  username: response.username,
  name: response.name,
  status: UserStatus.ONLINE,
  createdAt: new Date().toISOString(),
  updatedAt: new Date().toISOString(),
});

const RESET_PASSWORD_REDIRECT_DELAY_MS = 2000;

export const AuthStore = signalStore(
  { providedIn: 'root' },
  withState<AuthState>(createInitialAuthState),
  withMethods(
    (
      store,
      authService = inject(AuthService),
      router = inject(Router),
      destroyRef = inject(DestroyRef)
    ) => {
      const startRequest = (): boolean => {
        if (store.isLoading()) {
          return false;
        }
        patchState(store, { isLoading: true, error: null });
        return true;
      };

      const failRequest = (error: unknown): void => {
        patchState(store, { isLoading: false, error: toErrorMessage(error) });
      };

      const applyAuthResponse = (response: AuthResponse): void => {
        patchState(store, {
          user: mapAuthResponseToUser(response),
          isAuthenticated: true,
          isLoading: false,
          error: null,
        });
      };

      const clearSession = (): void => {
        authService.clearTokens();
        clearPendingVerificationEmail();
        patchState(store, initialAuthState);
      };

      return {
        clearSession,
        clearError(): void {
          patchState(store, { error: null });
        },

        async login(request: LoginRequest): Promise<void> {
          if (!startRequest()) {
            return;
          }
          try {
            applyAuthResponse(await firstValueFrom(authService.login(request)));
            await router.navigate([FULL_ROUTES.WELCOME]);
          } catch (error) {
            failRequest(error);
          }
        },

        async register(request: RegisterRequest): Promise<boolean> {
          if (!startRequest()) {
            return false;
          }
          try {
            await firstValueFrom(authService.register(request));
            savePendingVerificationEmail(request.email);
            patchState(store, {
              isLoading: false,
              pendingVerificationEmail: request.email,
            });
            await router.navigate([FULL_ROUTES.VERIFY_EMAIL]);
            return true;
          } catch (error) {
            failRequest(error);
            return false;
          }
        },

        async verifyEmail(request: VerifyEmailRequest): Promise<boolean> {
          if (!startRequest()) {
            return false;
          }
          try {
            await firstValueFrom(authService.verifyEmail(request));
            clearPendingVerificationEmail();
            patchState(store, { isLoading: false, pendingVerificationEmail: null });
            return true;
          } catch (error) {
            failRequest(error);
            return false;
          }
        },

        async resendVerification(request: ResendVerificationRequest): Promise<boolean> {
          if (!startRequest()) {
            return false;
          }
          try {
            await firstValueFrom(authService.resendVerification(request));
            savePendingVerificationEmail(request.email);
            patchState(store, {
              isLoading: false,
              pendingVerificationEmail: request.email,
            });
            return true;
          } catch (error) {
            failRequest(error);
            return false;
          }
        },

        async socialLogin(idToken: string): Promise<void> {
          if (!startRequest()) {
            return;
          }
          try {
            applyAuthResponse(await firstValueFrom(authService.loginWithGoogle(idToken)));
            await router.navigate([FULL_ROUTES.WELCOME]);
          } catch (error) {
            failRequest(error);
          }
        },

        async logout(): Promise<void> {
          const logoutRequest = authService.logout();
          clearSession();
          const pendingLogout = firstValueFrom(logoutRequest).catch(() => undefined);
          await router.navigate([FULL_ROUTES.LOGIN]);
          await pendingLogout;
        },

        async refreshToken(): Promise<void> {
          if (!startRequest()) {
            return;
          }
          try {
            applyAuthResponse(await firstValueFrom(authService.refreshToken()));
          } catch (error) {
            failRequest(error);
          }
        },

        async forgotPassword(request: ForgotPasswordRequest): Promise<boolean> {
          if (!startRequest()) {
            return false;
          }
          try {
            const response = await firstValueFrom(authService.forgotPassword(request));
            patchState(store, {
              isLoading: false,
              challengeToken: response.challengeToken ?? '',
            });
            return true;
          } catch (error) {
            failRequest(error);
            return false;
          }
        },

        async verifyResetCode(request: VerifyResetCodeRequest): Promise<boolean> {
          if (!startRequest()) {
            return false;
          }
          try {
            await firstValueFrom(authService.verifyResetCode(request));
            patchState(store, { isLoading: false });
            return true;
          } catch (error) {
            failRequest(error);
            return false;
          }
        },

        async resetPassword(request: ResetPasswordRequest): Promise<boolean> {
          if (!startRequest()) {
            return false;
          }
          try {
            await firstValueFrom(authService.resetPassword(request));
            patchState(store, { isLoading: false, challengeToken: null });
            timer(RESET_PASSWORD_REDIRECT_DELAY_MS)
              .pipe(takeUntilDestroyed(destroyRef))
              .subscribe(() => void router.navigate([FULL_ROUTES.LOGIN]));
            return true;
          } catch (error) {
            failRequest(error);
            return false;
          }
        },

        async changePassword(request: ChangePasswordRequest): Promise<boolean> {
          if (!startRequest()) {
            return false;
          }
          try {
            await firstValueFrom(authService.changePassword(request));
            patchState(store, { isLoading: false });
            return true;
          } catch (error) {
            failRequest(error);
            return false;
          }
        },

        async updateUsername(request: UpdateUsernameRequest): Promise<boolean> {
          if (!startRequest()) {
            return false;
          }
          try {
            const user = await firstValueFrom(authService.updateUsername(request));
            patchState(store, { user: { ...store.user(), ...user }, isLoading: false });
            return true;
          } catch (error) {
            failRequest(error);
            return false;
          }
        },

        async updateStatus(request: UpdateStatusRequest): Promise<boolean> {
          if (!startRequest()) {
            return false;
          }
          try {
            const user = await firstValueFrom(authService.updateStatus(request));
            patchState(store, { user: { ...store.user(), ...user }, isLoading: false });
            return true;
          } catch (error) {
            failRequest(error);
            return false;
          }
        },

        async hydrate(): Promise<void> {
          const token = authService.getAccessToken();
          if (!token) return;

          try {
            const response = await firstValueFrom(authService.getMe());
            const user: User = {
              ...response,
              status: UserStatus.ONLINE,
            };
            patchState(store, { user, isAuthenticated: true });
          } catch (error) {
            if (error instanceof HttpErrorResponse && error.status === 401) {
              clearSession();
            } else {
              failRequest(error);
            }
          }
        },
      };
    }
  )
);
