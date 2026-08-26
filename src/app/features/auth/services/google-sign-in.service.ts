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

  /** Google button can only be used when a client id is configured. */
  get enabled(): boolean {
    return !!this.googleClientId.trim();
  }

  /**
   * Renders the official Google "Sign in with Google" button into `container`.
   * Fails silently if GSI cannot be loaded or if no client id is configured,
   * so the email/password login keeps working as a fallback.
   */
  renderButton(container: HTMLElement, onCredential: (idToken: string) => void): void {
    if (!this.enabled) {
      return;
    }
    this.loadScript()
      .then(() => {
        const google = window.google;
        if (!google) {
          return;
        }
        google.accounts.id.initialize({
          client_id: this.googleClientId,
          callback: response => onCredential(response.credential),
        });
        google.accounts.id.renderButton(container, {
          type: 'standard',
          theme: 'outline',
          size: 'large',
          width: 380,
        });
      })
      .catch(() => {
        // GSI no disponible: se mantiene el login por correo como fallback.
      });
  }

  private loadScript(): Promise<void> {
    if (!this.scriptPromise) {
      this.scriptPromise = new Promise<void>((resolve, reject) => {
        const existing = document.querySelector(
          `script[src="${GSI_SCRIPT_URL}"]`
        ) as HTMLScriptElement | null;
        if (existing) {
          resolve();
          return;
        }
        const script = document.createElement('script');
        script.src = GSI_SCRIPT_URL;
        script.async = true;
        script.defer = true;
        script.onload = () => resolve();
        script.onerror = () => reject(new Error('Google Identity Services failed to load'));
        document.head.appendChild(script);
      });
    }
    return this.scriptPromise;
  }
}
