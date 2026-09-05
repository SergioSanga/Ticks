import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { API_ENDPOINTS, STORAGE_KEYS } from '../../../core/constants';
import {
  AuthResponse,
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
} from '../../../models';

@Injectable({
  providedIn: 'root',
})
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = environment.apiUrl;

  login(request: LoginRequest): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${this.apiUrl}${API_ENDPOINTS.AUTH.LOGIN}`, request)
      .pipe(tap(response => this.storeTokens(response)));
  }

  loginWithGoogle(idToken: string): Observable<AuthResponse> {
    const request: GoogleAuthRequest = { token: idToken };
    return this.http
      .post<AuthResponse>(`${this.apiUrl}${API_ENDPOINTS.AUTH.OAUTH2_GOOGLE}`, request)
      .pipe(tap(response => this.storeTokens(response)));
  }

  register(request: RegisterRequest): Observable<User> {
    return this.http.post<User>(`${this.apiUrl}${API_ENDPOINTS.AUTH.REGISTER}`, request);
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
    return this.http
      .post<void>(`${this.apiUrl}${API_ENDPOINTS.AUTH.LOGOUT}`, request)
      .pipe(tap(() => this.clearTokens()));
  }

  refreshToken(): Observable<AuthResponse> {
    const refreshToken = this.getRefreshToken();
    const request: RefreshTokenRequest = { refreshToken: refreshToken ?? '' };
    return this.http
      .post<AuthResponse>(`${this.apiUrl}${API_ENDPOINTS.AUTH.REFRESH}`, request)
      .pipe(tap(response => this.storeTokens(response)));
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
    return this.http.patch<User>(`${this.apiUrl}${API_ENDPOINTS.USERS.ME_USERNAME}`, request);
  }

  updateStatus(request: UpdateStatusRequest): Observable<User> {
    return this.http.patch<User>(`${this.apiUrl}${API_ENDPOINTS.USERS.ME_STATUS}`, request);
  }

  getMe(): Observable<User> {
    return this.http.get<User>(`${this.apiUrl}${API_ENDPOINTS.USERS.ME}`);
  }

  resetPassword(request: ResetPasswordRequest): Observable<void> {
    return this.http.post<void>(`${this.apiUrl}${API_ENDPOINTS.AUTH.RESET_PASSWORD}`, request);
  }

  getAccessToken(): string | null {
    return localStorage.getItem(STORAGE_KEYS.AUTH_TOKEN);
  }

  getRefreshToken(): string | null {
    return localStorage.getItem(STORAGE_KEYS.REFRESH_TOKEN);
  }

  isAuthenticated(): boolean {
    return !!this.getAccessToken();
  }

  private storeTokens(response: AuthResponse): void {
    localStorage.setItem(STORAGE_KEYS.AUTH_TOKEN, response.accessToken);
    localStorage.setItem(STORAGE_KEYS.REFRESH_TOKEN, response.refreshToken);
  }

  private clearTokens(): void {
    localStorage.removeItem(STORAGE_KEYS.AUTH_TOKEN);
    localStorage.removeItem(STORAGE_KEYS.REFRESH_TOKEN);
    localStorage.removeItem(STORAGE_KEYS.USER);
  }
}
