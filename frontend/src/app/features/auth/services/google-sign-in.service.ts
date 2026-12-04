import { Injectable } from '@angular/core';
import { environment } from '../../../../environments/environment';

/** Minimal typing for the Google Identity Services global (loaded from the GSI script). */
interface GoogleIdentityServices {
  accounts: {
    id: {
      initialize: (config: {
        client_id: string;
        callback: (response: { credential: string }) => void;
      }) => void;
      renderButton: (element: HTMLElement, options: Record<string, unknown>) => void;
    };
  };
}

declare global {
  interface Window {
    google?: GoogleIdentityServices;
  }
}

const GSI_SCRIPT_URL = 'https://accounts.google.com/gsi/client';

@Injectable({ providedIn: 'root' })
export class GoogleSignInService {
  private readonly googleClientId = environment.googleClientId;
  private scriptPromise: Promise<void> | null = null;
  private initialized = false;
  private credentialHandler: ((idToken: string) => void) | undefined;
  private readonly renderVersions = new WeakMap<HTMLElement, object>();

  /** Google button can only be used when a client id is configured. */
  get enabled(): boolean {
    return !!this.googleClientId.trim();
  }

  renderButton(
    container: HTMLElement,
    onCredential: (idToken: string) => void,
    onError: () => void = () => undefined,
    mode: 'login' | 'register' = 'login'
  ): void {
    if (!this.enabled) {
      return;
    }
    const version = {};
    this.renderVersions.set(container, version);
    this.loadScript()
      .then(() => {
        const google = window.google;
        if (!container.isConnected || this.renderVersions.get(container) !== version) {
          return;
        }
        if (!google) throw new Error('Google Identity Services is unavailable');
        this.credentialHandler = idToken => {
          if (container.isConnected) onCredential(idToken);
        };
        if (!this.initialized) {
          google.accounts.id.initialize({
            client_id: this.googleClientId,
            callback: response => {
              if (response.credential) this.credentialHandler?.(response.credential);
            },
          });
          this.initialized = true;
        }
        container.replaceChildren();
        google.accounts.id.renderButton(container, {
          type: 'standard',
          text: mode === 'register' ? 'signup_with' : 'signin_with',
          locale: 'es',
          theme: 'outline',
          size: 'large',
          width: Math.min(400, container.clientWidth || 200),
        });
      })
      .catch(() => {
        if (container.isConnected && this.renderVersions.get(container) === version) onError();
      });
  }

  private loadScript(): Promise<void> {
    if (window.google) return Promise.resolve();
    if (!this.scriptPromise) {
      this.scriptPromise = new Promise<void>((resolve, reject) => {
        const existing = document.querySelector(
          `script[src="${GSI_SCRIPT_URL}"]`
        ) as HTMLScriptElement | null;
        const script = existing ?? document.createElement('script');
        script.src = GSI_SCRIPT_URL;
        script.async = true;
        script.defer = true;
        const cleanup = () => {
          clearTimeout(timeout);
          script.removeEventListener('load', onLoad);
          script.removeEventListener('error', onFailure);
        };
        const onLoad = () => {
          if (!window.google) return onFailure();
          cleanup();
          resolve();
        };
        const onFailure = () => {
          cleanup();
          script.remove();
          reject(new Error('Google Identity Services failed to load'));
        };
        const timeout = setTimeout(onFailure, 10000);
        script.addEventListener('load', onLoad);
        script.addEventListener('error', onFailure);
        if (!existing) document.head.appendChild(script);
      }).catch(error => {
        this.scriptPromise = null;
        throw error;
      });
    }
    return this.scriptPromise;
  }
}
