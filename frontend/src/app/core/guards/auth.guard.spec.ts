import * as core from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot } from '@angular/router';
import { authGuard } from './auth.guard';
import { FULL_ROUTES, STORAGE_KEYS } from '../constants';

jest.mock('@angular/core', () => ({
  ...jest.requireActual('@angular/core'),
  isDevMode: jest.fn(() => true),
}));

describe('authGuard', () => {
  const navigate = jest.fn();
  const createUrlTree = jest.fn().mockReturnValue({} as never);
  const check = () =>
    TestBed.runInInjectionContext(() =>
      authGuard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot)
    );

  beforeEach(() => {
    localStorage.clear();
    navigate.mockClear();
    createUrlTree.mockClear();
    TestBed.configureTestingModule({
      providers: [{ provide: Router, useValue: { navigate, createUrlTree } }],
    });
  });

  afterEach(() => {
    jest.restoreAllMocks();
    localStorage.clear();
  });

  it('does not allow a development bypass in production', () => {
    jest.mocked(core.isDevMode).mockReturnValue(false);
    localStorage.setItem('dev_bypass_auth', '1');
    const result = check();
    expect(createUrlTree).toHaveBeenCalledWith([FULL_ROUTES.LOGIN]);
    expect(result).not.toBe(true);
  });

  it('preserves the explicit development bypass', () => {
    jest.mocked(core.isDevMode).mockReturnValue(true);
    localStorage.setItem('dev_bypass_auth', '1');
    expect(check()).toBe(true);
  });

  it('allows a stored session', () => {
    localStorage.setItem(STORAGE_KEYS.AUTH_TOKEN, 'access-token');
    expect(check()).toBe(true);
  });
});
