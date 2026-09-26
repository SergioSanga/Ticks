import { DestroyRef, inject } from '@angular/core';
import { Router } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { patchState, signalStore, withMethods, withState } from '@ngrx/signals';
import { firstValueFrom, timer, TimeoutError } from 'rxjs';
import { FULL_ROUTES, STORAGE_KEYS } from '../../../core/constants';
import { RETURN_URL_PARAM, toSafeReturnUrl } from '../../../core/return-url';
import {
  AuthResponse,
  LoginResponse,
  isMfaChallenge,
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
  mfaChallengeToken: string | null;
  rememberMfaSession: boolean;
}

export const initialAuthState: AuthState = {
  user: null,
  isAuthenticated: false,
  isLoading: false,
  error: null,
  challengeToken: null,
  pendingVerificationEmail: null,
  mfaChallengeToken: null,
  rememberMfaSession: false,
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

      const finishLogin = async (response: LoginResponse, rememberMe: boolean): Promise<void> => {
        if (isMfaChallenge(response)) {
          patchState(store, {
            mfaChallengeToken: response.mfaChallengeToken,
            rememberMfaSession: rememberMe,
            user: null,
            isAuthenticated: false,
            isLoading: false,
            error: null,
          });
          return;
        }
        applyAuthResponse(response);
        patchState(store, { mfaChallengeToken: null });
        const returnUrl = toSafeReturnUrl(
          router.parseUrl(router.url).queryParamMap.get(RETURN_URL_PARAM)
        );
        if (returnUrl) {
          await router.navigateByUrl(returnUrl);
        } else {
          await router.navigate([FULL_ROUTES.WELCOME]);
        }
      };

      const clearSession = (): void => {
        authService.clearTokens();
        clearPendingVerificationEmail();
        patchState(store, initialAuthState);
      };

      return {
        clearSession,
        cancelMfa(): void {
          patchState(store, { mfaChallengeToken: null, rememberMfaSession: false, error: null });
        },
        async resendMfa(): Promise<void> {
          const challenge = store.mfaChallengeToken();
          if (!challenge || !startRequest()) return;
          try {
            const response = await firstValueFrom(authService.resendMfa(challenge));
            patchState(store, { mfaChallengeToken: response.mfaChallengeToken, isLoading: false });
          } catch (error) {
            failRequest(error);
          }
        },
        async completeMfa(code: string): Promise<void> {
          const challenge = store.mfaChallengeToken();
          if (!challenge || !startRequest()) return;
          try {
            const response = await firstValueFrom(
              authService.completeMfa(challenge, code, store.rememberMfaSession())
            );
            await finishLogin(response, store.rememberMfaSession());
          } catch (error) {
            failRequest(error);
          }
        },
        clearError(): void {
          patchState(store, { error: null });
        },

        async login(request: LoginRequest, rememberMe = true): Promise<void> {
          if (!startRequest()) {
            return;
          }
          try {
            await finishLogin(
              await firstValueFrom(authService.login(request, rememberMe)),
              rememberMe
            );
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

        async socialLogin(idToken: string, rememberMe = true): Promise<void> {
          if (!startRequest()) {
            return;
          }
          try {
            await finishLogin(
              await firstValueFrom(authService.loginWithGoogle(idToken, rememberMe)),
              rememberMe
            );
          } catch (error) {
            failRequest(
              error instanceof TimeoutError
                ? 'Google tardó demasiado en responder. Vuelve a intentarlo.'
                : error
            );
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
