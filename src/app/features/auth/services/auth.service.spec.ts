import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../../environments/environment';
import { API_ENDPOINTS, STORAGE_KEYS } from '../../../core/constants';
import { clearAuthStorage } from '../../../core/auth-storage';
import { RegisterRequest } from '../../../models';
import { AuthService } from './auth.service';

describe('AuthService', () => {
  let service: AuthService;
  let httpController: HttpTestingController;

  beforeEach(() => {
    clearAuthStorage();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });

    service = TestBed.inject(AuthService);
    httpController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpController.verify();
    clearAuthStorage();
  });

  it('stores no session when the first factor requires MFA', () => {
    service.login({ email: 'user@test.com', password: 'Password123!' }, false).subscribe();
    httpController
      .expectOne(`${environment.apiUrl}/auth/login`)
      .flush({ mfaChallengeToken: 'mfa-proof', accessToken: null, refreshToken: null });
    expect(service.getAccessToken()).toBeNull();
    expect(service.getRefreshToken()).toBeNull();
  });

  it('stores MFA completion in the requested temporary storage', () => {
    const tokens: Array<string | null> = [];
    service.accessTokenChanges.subscribe(token => tokens.push(token));
    service.completeMfa('mfa-proof', '123456', false).subscribe();
    const request = httpController.expectOne(`${environment.apiUrl}/auth/login/mfa`);
    expect(request.request.body).toEqual({ challengeToken: 'mfa-proof', code: '123456' });
    request.flush({ accessToken: 'access', refreshToken: 'refresh' });
    expect(sessionStorage.getItem(STORAGE_KEYS.AUTH_TOKEN)).toBe('access');
    expect(localStorage.getItem(STORAGE_KEYS.AUTH_TOKEN)).toBeNull();
    expect(tokens).toEqual([null, 'access']);
  });

  it('preserves temporary storage after refresh', () => {
    sessionStorage.setItem(STORAGE_KEYS.AUTH_TOKEN, 'old-access');
    sessionStorage.setItem(STORAGE_KEYS.REFRESH_TOKEN, 'old-refresh');
    service.refreshToken().subscribe();
    httpController
      .expectOne(`${environment.apiUrl}/auth/refresh`)
      .flush({ accessToken: 'new-access', refreshToken: 'new-refresh' });
    expect(sessionStorage.getItem(STORAGE_KEYS.AUTH_TOKEN)).toBe('new-access');
    expect(localStorage.getItem(STORAGE_KEYS.AUTH_TOKEN)).toBeNull();
  });

  it('emits refreshed and cleared access tokens', () => {
    const tokens: Array<string | null> = [];
    service.accessTokenChanges.subscribe(token => tokens.push(token));
    sessionStorage.setItem(STORAGE_KEYS.REFRESH_TOKEN, 'old-refresh');
    service.refreshToken().subscribe();
    httpController
      .expectOne(`${environment.apiUrl}/auth/refresh`)
      .flush({ accessToken: 'new-access', refreshToken: 'new-refresh' });
    service.clearTokens();

    expect(tokens).toEqual([null, 'new-access', null]);
  });

  it('registers a user through the public registration endpoint', () => {
    const request: RegisterRequest = {
      username: 'jane.doe',
      email: 'jane@example.com',
      password: 'SecurePass123!',
      name: 'Jane Doe',
    };

    service.register(request).subscribe();

    const httpRequest = httpController.expectOne(
      `${environment.apiUrl}${API_ENDPOINTS.AUTH.REGISTER}`
    );
    expect(httpRequest.request.method).toBe('POST');
    expect(httpRequest.request.body).toEqual(request);
    httpRequest.flush({});
  });

  it('verifies an email using the token from the confirmation link', () => {
    service.verifyEmail({ token: 'verification-token' }).subscribe();

    const httpRequest = httpController.expectOne(
      `${environment.apiUrl}${API_ENDPOINTS.AUTH.VERIFY_EMAIL}`
    );
    expect(httpRequest.request.method).toBe('POST');
    expect(httpRequest.request.body).toEqual({ token: 'verification-token' });
    httpRequest.flush(null);
  });

  it('requests a new verification email for the pending account', () => {
    service.resendVerification({ email: 'jane@example.com' }).subscribe();

    const httpRequest = httpController.expectOne(
      `${environment.apiUrl}${API_ENDPOINTS.AUTH.RESEND_VERIFICATION}`
    );
    expect(httpRequest.request.method).toBe('POST');
    expect(httpRequest.request.body).toEqual({ email: 'jane@example.com' });
    httpRequest.flush(null);
  });
});
