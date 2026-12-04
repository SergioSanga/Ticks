import { STORAGE_KEYS } from './constants';

export const getAccessToken = (): string | null =>
  sessionStorage.getItem(STORAGE_KEYS.AUTH_TOKEN) ?? localStorage.getItem(STORAGE_KEYS.AUTH_TOKEN);

export const getRefreshToken = (): string | null =>
  sessionStorage.getItem(STORAGE_KEYS.REFRESH_TOKEN) ??
  localStorage.getItem(STORAGE_KEYS.REFRESH_TOKEN);

export const isPersistentSession = (): boolean =>
  sessionStorage.getItem(STORAGE_KEYS.REFRESH_TOKEN) === null;

export function clearAuthStorage(): void {
  for (const storage of [localStorage, sessionStorage]) {
    storage.removeItem(STORAGE_KEYS.AUTH_TOKEN);
    storage.removeItem(STORAGE_KEYS.REFRESH_TOKEN);
    storage.removeItem(STORAGE_KEYS.USER);
  }
}

export function storeAuthTokens(
  accessToken: string,
  refreshToken: string,
  rememberMe: boolean
): void {
  clearAuthStorage();
  const storage = rememberMe ? localStorage : sessionStorage;
  storage.setItem(STORAGE_KEYS.AUTH_TOKEN, accessToken);
  storage.setItem(STORAGE_KEYS.REFRESH_TOKEN, refreshToken);
}
