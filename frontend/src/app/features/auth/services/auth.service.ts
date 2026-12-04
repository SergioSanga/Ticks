import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject, finalize, map, Observable, shareReplay, tap, throwError, timeout } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { API_ENDPOINTS } from '../../../core/constants';
import {
  clearAuthStorage,
  getAccessToken,
  getRefreshToken,
  isPersistentSession,
  storeAuthTokens,
} from '../../../core/auth-storage';
import {
  AuthResponse,
  LoginResponse,
  MfaChallengeResponse,
  isMfaChallenge,
  ChangePasswordRequest,
  ForgotPasswordRequest,
  GoogleAuthRequest,
  LoginRequest,
  RegisterRequest,
  LogoutRequest,
  RefreshTokenRequest,
  ResendVerificationRequest,
  ResetChallengeResponse,
  ResetPasswordRequest,
  UpdateStatusRequest,
  UpdateUsernameRequest,
  VerifyResetCodeRequest,
  VerifyEmailRequest,
  UsernameAvailabilityResponse,
  User,
  UserStatus,
} from '../../../models';

const toClientUser = (user: User): User => ({
  ...user,
  status: (user.status?.toLowerCase() ?? UserStatus.OFFLINE) as UserStatus,
});

@Injectable({
  providedIn: 'root',
})
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = environment.apiUrl;
  private readonly accessTokenSubject = new BehaviorSubject<string | null>(getAccessToken());
  private refreshRequest: Observable<AuthResponse> | undefined;

  readonly accessTokenChanges = this.accessTokenSubject.asObservable();

  login(request: LoginRequest, rememberMe = true): Observable<LoginResponse> {
    return this.http
      .post<LoginResponse>(`${this.apiUrl}${API_ENDPOINTS.AUTH.LOGIN}`, request)
      .pipe(tap(response => this.handleLoginResponse(response, rememberMe)));
  }

  loginWithGoogle(idToken: string, rememberMe = true): Observable<LoginResponse> {
    const request: GoogleAuthRequest = { token: idToken };
    return this.http
      .post<LoginResponse>(`${this.apiUrl}${API_ENDPOINTS.AUTH.OAUTH2_GOOGLE}`, request)
      .pipe(
        timeout(15000),
        tap(response => this.handleLoginResponse(response, rememberMe))
      );
  }

  completeMfa(challengeToken: string, code: string, rememberMe: boolean): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${this.apiUrl}/auth/login/mfa`, { challengeToken, code })
      .pipe(tap(response => this.storeTokens(response, rememberMe)));
  }

  private handleLoginResponse(response: LoginResponse, rememberMe: boolean): void {
    if (isMfaChallenge(response)) this.clearTokens();
    else this.storeTokens(response, rememberMe);
  }

  resendMfa(challengeToken: string): Observable<MfaChallengeResponse> {
    return this.http.post<MfaChallengeResponse>(`${this.apiUrl}/auth/login/mfa/resend`, {
      challengeToken,
    });
  }

  getMfaStatus(): Observable<{ enabled: boolean }> {
    return this.http.get<{ enabled: boolean }>(`${this.apiUrl}/auth/mfa/status`);
  }

  setMfaEnabled(enabled: boolean): Observable<unknown> {
    return this.http.post(`${this.apiUrl}/auth/mfa/${enabled ? 'enable' : 'disable'}`, {});
  }

  register(request: RegisterRequest): Observable<User> {
    return this.http
      .post<User>(`${this.apiUrl}${API_ENDPOINTS.AUTH.REGISTER}`, request)
      .pipe(map(toClientUser));
  }

  verifyEmail(request: VerifyEmailRequest): Observable<void> {
    return this.http.post<void>(`${this.apiUrl}${API_ENDPOINTS.AUTH.VERIFY_EMAIL}`, request);
  }

  resendVerification(request: ResendVerificationRequest): Observable<void> {
    return this.http.post<void>(`${this.apiUrl}${API_ENDPOINTS.AUTH.RESEND_VERIFICATION}`, request);
  }

  checkUsername(username: string): Observable<UsernameAvailabilityResponse> {
    return this.http.get<UsernameAvailabilityResponse>(
      `${this.apiUrl}${API_ENDPOINTS.USERS.CHECK_USERNAME}`,
      {
        params: { username },
      }
    );
  }

  logout(): Observable<void> {
    const refreshToken = this.getRefreshToken();
    const request: LogoutRequest = { refreshToken: refreshToken ?? '' };
    this.clearTokens();
    return this.http
      .post<void>(`${this.apiUrl}${API_ENDPOINTS.AUTH.LOGOUT}`, request)
      .pipe(timeout(10000));
  }

  refreshToken(): Observable<AuthResponse> {
    if (this.refreshRequest) return this.refreshRequest;
    const refreshToken = this.getRefreshToken();
    if (!refreshToken) return throwError(() => new Error('No refresh token available'));
    const request: RefreshTokenRequest = { refreshToken };
    const refreshRequest = this.http
      .post<AuthResponse>(`${this.apiUrl}${API_ENDPOINTS.AUTH.REFRESH}`, request)
      .pipe(
        timeout(10000),
        tap(response => {
          if (this.getRefreshToken() !== refreshToken) {
            throw new Error('Authentication session changed');
          }
          this.storeTokens(response);
        }),
        finalize(() => {
          if (this.refreshRequest === refreshRequest) this.refreshRequest = undefined;
        }),
        shareReplay({ bufferSize: 1, refCount: false })
      );
    this.refreshRequest = refreshRequest;
    return refreshRequest;
  }

  forgotPassword(request: ForgotPasswordRequest): Observable<ResetChallengeResponse> {
    return this.http.post<ResetChallengeResponse>(
      `${this.apiUrl}${API_ENDPOINTS.AUTH.FORGOT_PASSWORD}`,
      request
    );
  }

  verifyResetCode(request: VerifyResetCodeRequest): Observable<void> {
    return this.http.post<void>(`${this.apiUrl}${API_ENDPOINTS.AUTH.VERIFY_RESET_CODE}`, request);
  }

  changePassword(request: ChangePasswordRequest): Observable<void> {
    return this.http.patch<void>(`${this.apiUrl}${API_ENDPOINTS.USERS.ME_PASSWORD}`, request);
  }

  updateUsername(request: UpdateUsernameRequest): Observable<User> {
    return this.http
      .patch<User>(`${this.apiUrl}${API_ENDPOINTS.USERS.ME_USERNAME}`, request)
      .pipe(map(toClientUser));
  }

  updateStatus(request: UpdateStatusRequest): Observable<User> {
    return this.http
      .patch<User>(`${this.apiUrl}${API_ENDPOINTS.USERS.ME_STATUS}`, {
        status: request.status.toUpperCase(),
      })
      .pipe(map(toClientUser));
  }

  getMe(): Observable<User> {
    return this.http.get<User>(`${this.apiUrl}${API_ENDPOINTS.USERS.ME}`).pipe(map(toClientUser));
  }

  resetPassword(request: ResetPasswordRequest): Observable<void> {
    return this.http.post<void>(`${this.apiUrl}${API_ENDPOINTS.AUTH.RESET_PASSWORD}`, request);
  }

  getAccessToken(): string | null {
    return getAccessToken();
  }

  getRefreshToken(): string | null {
    return getRefreshToken();
  }

  isAuthenticated(): boolean {
    return !!this.getAccessToken();
  }

  private storeTokens(response: AuthResponse, rememberMe = isPersistentSession()): void {
    storeAuthTokens(response.accessToken, response.refreshToken, rememberMe);
    this.accessTokenSubject.next(response.accessToken);
  }

  clearTokens(): void {
    this.refreshRequest = undefined;
    clearAuthStorage();
    this.accessTokenSubject.next(null);
  }
}
