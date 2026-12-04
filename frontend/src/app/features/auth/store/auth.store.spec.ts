import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { of, Subject, throwError, TimeoutError } from 'rxjs';
import { FULL_ROUTES, STORAGE_KEYS } from '../../../core/constants';
import { AuthService } from '../services/auth.service';
import { AuthStore } from './auth.store';

describe('AuthStore registration verification', () => {
  const request = {
    username: 'jane.doe',
    email: 'jane@example.com',
    password: 'SecurePass123!',
    name: 'Jane Doe',
  };
  let store: InstanceType<typeof AuthStore>;
  const service = {
    register: jest.fn(),
    verifyEmail: jest.fn(),
    resendVerification: jest.fn(),
  };
  const navigate = jest.fn();

  beforeEach(() => {
    jest.resetAllMocks();
    sessionStorage.clear();
    navigate.mockResolvedValue(true);
    TestBed.configureTestingModule({
      providers: [
        { provide: AuthService, useValue: service },
        { provide: Router, useValue: { navigate } },
      ],
    });
  });

  afterEach(() => sessionStorage.clear());

  it('redirects registration to email confirmation without authenticating the user', async () => {
    service.register.mockReturnValue(of({}));
    store = TestBed.inject(AuthStore);

    expect(await store.register(request)).toBe(true);

    expect(navigate).toHaveBeenCalledWith([FULL_ROUTES.VERIFY_EMAIL]);
    expect(store.isAuthenticated()).toBe(false);
    expect(store.pendingVerificationEmail()).toBe(request.email);
    expect(sessionStorage.getItem(STORAGE_KEYS.PENDING_VERIFICATION_EMAIL)).toBe(request.email);
    expect(store.isLoading()).toBe(false);
  });

  it('restores the pending email when the store is recreated after a reload', () => {
    sessionStorage.setItem(STORAGE_KEYS.PENDING_VERIFICATION_EMAIL, request.email);

    store = TestBed.inject(AuthStore);

    expect(store.pendingVerificationEmail()).toBe(request.email);
    expect(store.isAuthenticated()).toBe(false);
  });

  it('keeps the user on registration and shows a connection error when the server is unreachable', async () => {
    service.register.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 0 })));
    store = TestBed.inject(AuthStore);

    expect(await store.register(request)).toBe(false);

    expect(navigate).not.toHaveBeenCalled();
    expect(store.error()).toContain('No pudimos conectar con el servidor');
    expect(store.isLoading()).toBe(false);
    expect(sessionStorage.getItem(STORAGE_KEYS.PENDING_VERIFICATION_EMAIL)).toBeNull();
  });

  it('prevents duplicate registration requests while submission is pending', async () => {
    const response = new Subject<object>();
    service.register.mockReturnValue(response);
    store = TestBed.inject(AuthStore);

    const pending = store.register(request);
    expect(await store.register(request)).toBe(false);
    expect(service.register).toHaveBeenCalledTimes(1);

    response.next({});
    response.complete();
    expect(await pending).toBe(true);
  });

  it('clears the pending email after successful verification', async () => {
    sessionStorage.setItem(STORAGE_KEYS.PENDING_VERIFICATION_EMAIL, request.email);
    service.verifyEmail.mockReturnValue(of(null));
    store = TestBed.inject(AuthStore);

    expect(await store.verifyEmail({ token: 'valid-token' })).toBe(true);

    expect(store.pendingVerificationEmail()).toBeNull();
    expect(sessionStorage.getItem(STORAGE_KEYS.PENDING_VERIFICATION_EMAIL)).toBeNull();
    expect(store.isAuthenticated()).toBe(false);
  });

  it('preserves the pending email when an expired token requires another link', async () => {
    sessionStorage.setItem(STORAGE_KEYS.PENDING_VERIFICATION_EMAIL, request.email);
    service.verifyEmail.mockReturnValue(
      throwError(() => new HttpErrorResponse({ status: 400, error: { message: 'Token expired' } }))
    );
    store = TestBed.inject(AuthStore);

    expect(await store.verifyEmail({ token: 'expired-token' })).toBe(false);

    expect(store.error()).toBe('Token expired');
    expect(store.pendingVerificationEmail()).toBe(request.email);
    expect(sessionStorage.getItem(STORAGE_KEYS.PENDING_VERIFICATION_EMAIL)).toBe(request.email);
  });

  it('keeps the previous pending email when resend is rate limited', async () => {
    sessionStorage.setItem(STORAGE_KEYS.PENDING_VERIFICATION_EMAIL, request.email);
    service.resendVerification.mockReturnValue(
      throwError(
        () => new HttpErrorResponse({ status: 429, error: { message: 'Try again later' } })
      )
    );
    store = TestBed.inject(AuthStore);

    expect(await store.resendVerification({ email: 'other@example.com' })).toBe(false);

    expect(store.error()).toBe('Try again later');
    expect(store.isLoading()).toBe(false);
    expect(sessionStorage.getItem(STORAGE_KEYS.PENDING_VERIFICATION_EMAIL)).toBe(request.email);
  });
});

describe('AuthStore Google login', () => {
  const loginWithGoogle = jest.fn();
  const navigate = jest.fn();
  beforeEach(() => {
    jest.resetAllMocks();
    navigate.mockResolvedValue(true);
    TestBed.configureTestingModule({
      providers: [
        { provide: AuthService, useValue: { loginWithGoogle } },
        { provide: Router, useValue: { navigate } },
      ],
    });
  });

  it('releases loading after timeout, blocks duplicates and allows retry', async () => {
    const pending = new Subject<never>();
    loginWithGoogle.mockReturnValue(pending);
    const store = TestBed.inject(AuthStore);
    const first = store.socialLogin('google-token', false);
    await store.socialLogin('duplicate', false);
    expect(loginWithGoogle).toHaveBeenCalledTimes(1);
    expect(store.isLoading()).toBe(true);
    pending.error(new TimeoutError());
    await first;
    expect(store.isLoading()).toBe(false);
    expect(store.error()).toContain('Vuelve a intentarlo');
    expect(navigate).not.toHaveBeenCalled();
    loginWithGoogle.mockReturnValue(of({ accessToken: 'access', userId: 'google-user' }));
    await store.socialLogin('retry-token', false);
    expect(store.isAuthenticated()).toBe(true);
    expect(store.error()).toBeNull();
    expect(navigate).toHaveBeenCalledWith([FULL_ROUTES.WELCOME]);
  });
});
