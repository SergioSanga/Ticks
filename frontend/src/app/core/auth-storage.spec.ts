import {
  clearAuthStorage,
  getAccessToken,
  getRefreshToken,
  isPersistentSession,
  storeAuthTokens,
} from './auth-storage';
import { STORAGE_KEYS } from './constants';

describe('authentication storage', () => {
  beforeEach(clearAuthStorage);
  afterEach(clearAuthStorage);

  it('keeps temporary sessions out of localStorage', () => {
    storeAuthTokens('access', 'refresh', false);
    expect(sessionStorage.getItem(STORAGE_KEYS.AUTH_TOKEN)).toBe('access');
    expect(localStorage.getItem(STORAGE_KEYS.AUTH_TOKEN)).toBeNull();
    expect(getRefreshToken()).toBe('refresh');
    expect(isPersistentSession()).toBe(false);
  });

  it('remembers sessions and removes stale tokens when switching storage', () => {
    storeAuthTokens('temporary', 'temporary-refresh', false);
    storeAuthTokens('remembered', 'remembered-refresh', true);
    expect(getAccessToken()).toBe('remembered');
    expect(isPersistentSession()).toBe(true);
    expect(sessionStorage.getItem(STORAGE_KEYS.AUTH_TOKEN)).toBeNull();
  });

  it('preserves the storage choice on token renewal', () => {
    storeAuthTokens('access', 'refresh', false);
    storeAuthTokens('renewed', 'rotated', isPersistentSession());
    expect(sessionStorage.getItem(STORAGE_KEYS.AUTH_TOKEN)).toBe('renewed');
    expect(localStorage.getItem(STORAGE_KEYS.REFRESH_TOKEN)).toBeNull();
  });

  it('clears both storage locations on logout', () => {
    storeAuthTokens('access', 'refresh', true);
    sessionStorage.setItem(STORAGE_KEYS.AUTH_TOKEN, 'stale');
    clearAuthStorage();
    expect(getAccessToken()).toBeNull();
    expect(getRefreshToken()).toBeNull();
  });
});
