import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { patchState } from '@ngrx/signals';
import { AuthService } from '../../features/auth/services/auth.service';
import { AuthStore } from '../../features/auth/store/auth.store';
import { STORAGE_KEYS } from '../constants';
import { authInterceptor } from './auth.interceptor';
import { errorInterceptor } from './error.interceptor';

describe('Authentication renewal', () => {
  let http: HttpClient;
  let controller: HttpTestingController;
  let service: AuthService;
  let store: InstanceType<typeof AuthStore>;
  const navigate = jest.fn();
  const renewed = { accessToken: 'new-access', refreshToken: 'new-refresh' };

  beforeEach(() => {
    localStorage.clear();
    sessionStorage.clear();
    navigate.mockReset().mockResolvedValue(true);
    localStorage.setItem(STORAGE_KEYS.AUTH_TOKEN, 'old-access');
    localStorage.setItem(STORAGE_KEYS.REFRESH_TOKEN, 'old-refresh');
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor, errorInterceptor])),
        provideHttpClientTesting(),
        { provide: Router, useValue: { navigate } },
      ],
    });
    http = TestBed.inject(HttpClient);
    controller = TestBed.inject(HttpTestingController);
    service = TestBed.inject(AuthService);
    store = TestBed.inject(AuthStore);
    patchState(store, { isAuthenticated: true });
  });

  afterEach(() => {
    controller.verify();
    localStorage.clear();
    sessionStorage.clear();
  });

  it('shares renewal between concurrent expired requests and retries each once', () => {
    const first = jest.fn();
    const second = jest.fn();
    http.get('/api/v1/users/me').subscribe(first);
    http.get('/api/v1/workspaces').subscribe(second);
    controller
      .expectOne('/api/v1/users/me')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    controller
      .expectOne('/api/v1/workspaces')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    const refresh = controller.expectOne('/api/v1/auth/refresh');
    expect(refresh.request.body).toEqual({ refreshToken: 'old-refresh' });
    refresh.flush(renewed);
    const me = controller.expectOne('/api/v1/users/me');
    const workspaces = controller.expectOne('/api/v1/workspaces');
    expect(me.request.headers.get('Authorization')).toBe('Bearer new-access');
    expect(workspaces.request.headers.get('Authorization')).toBe('Bearer new-access');
    me.flush({ id: 'user' });
    workspaces.flush([]);
    expect(first).toHaveBeenCalledWith({ id: 'user' });
    expect(second).toHaveBeenCalledWith([]);
    expect(navigate).not.toHaveBeenCalled();
  });

  it('uses the renewed token when a delayed unauthorized response arrives', () => {
    http.get('/api/v1/users/me').subscribe();
    http.get('/api/v1/workspaces').subscribe();
    const delayed = controller.expectOne('/api/v1/workspaces');
    controller
      .expectOne('/api/v1/users/me')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    controller.expectOne('/api/v1/auth/refresh').flush(renewed);
    controller.expectOne('/api/v1/users/me').flush({});
    delayed.flush(null, { status: 401, statusText: 'Unauthorized' });
    controller.expectNone('/api/v1/auth/refresh');
    const retried = controller.expectOne('/api/v1/workspaces');
    expect(retried.request.headers.get('Authorization')).toBe('Bearer new-access');
    retried.flush([]);
  });

  it('clears both stored credentials and the store when renewal is rejected', () => {
    http.get('/api/v1/users/me').subscribe({ error: jest.fn() });
    controller
      .expectOne('/api/v1/users/me')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    controller
      .expectOne('/api/v1/auth/refresh')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    expect(service.getAccessToken()).toBeNull();
    expect(service.getRefreshToken()).toBeNull();
    expect(store.isAuthenticated()).toBe(false);
    expect(navigate).toHaveBeenCalledTimes(1);
  });

  it('does not destroy the session for a temporary renewal network failure', () => {
    http.get('/api/v1/users/me').subscribe({ error: jest.fn() });
    controller
      .expectOne('/api/v1/users/me')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    controller.expectOne('/api/v1/auth/refresh').error(new ProgressEvent('error'));
    expect(service.getRefreshToken()).toBe('old-refresh');
    expect(store.isAuthenticated()).toBe(true);
    expect(navigate).not.toHaveBeenCalled();
  });

  it('does not treat an invalid recovery code as an expired authenticated session', () => {
    service
      .verifyResetCode({ challengeToken: 'challenge', code: '123456' })
      .subscribe({ error: jest.fn() });
    controller
      .expectOne('/api/v1/auth/verify-reset-code')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    controller.expectNone('/api/v1/auth/refresh');
    expect(service.getAccessToken()).toBe('old-access');
    expect(navigate).not.toHaveBeenCalled();
  });

  it('stops after one retry if the renewed access token is rejected', () => {
    http.get('/api/v1/users/me').subscribe({ error: jest.fn() });
    controller
      .expectOne('/api/v1/users/me')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    controller.expectOne('/api/v1/auth/refresh').flush(renewed);
    controller
      .expectOne('/api/v1/users/me')
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    controller.expectNone('/api/v1/auth/refresh');
    expect(store.isAuthenticated()).toBe(false);
  });

  it('logs out locally even when the logout endpoint is unavailable', async () => {
    const logout = store.logout();
    expect(service.getAccessToken()).toBeNull();
    expect(store.isAuthenticated()).toBe(false);
    const request = controller.expectOne('/api/v1/auth/logout');
    expect(request.request.body).toEqual({ refreshToken: 'old-refresh' });
    request.error(new ProgressEvent('error'));
    await logout;
    expect(service.getRefreshToken()).toBeNull();
    expect(navigate).toHaveBeenCalled();
  });

  it('does not restore credentials when renewal finishes after logout', () => {
    const error = jest.fn();
    service.refreshToken().subscribe({ error });
    const refresh = controller.expectOne('/api/v1/auth/refresh');
    service.logout().subscribe();
    controller.expectOne('/api/v1/auth/logout').flush(null);
    refresh.flush(renewed);
    expect(error).toHaveBeenCalled();
    expect(service.getAccessToken()).toBeNull();
    expect(service.getRefreshToken()).toBeNull();
  });
});
