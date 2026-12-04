import { fakeAsync, flushMicrotasks, TestBed, tick } from '@angular/core/testing';
import { GoogleSignInService } from './google-sign-in.service';

describe('GoogleSignInService', () => {
  let service: GoogleSignInService;
  let container: HTMLDivElement;
  const scriptSelector = 'script[src="https://accounts.google.com/gsi/client"]';

  function installGoogle(): void {
    window.google = { accounts: { id: { initialize: jest.fn(), renderButton: jest.fn() } } };
  }

  beforeEach(() => {
    delete window.google;
    document.querySelector(scriptSelector)?.remove();
    service = TestBed.inject(GoogleSignInService);
    container = document.createElement('div');
    Object.defineProperty(container, 'clientWidth', { value: 288 });
    document.body.appendChild(container);
  });

  afterEach(() => {
    container.remove();
    document.querySelector(scriptSelector)?.remove();
    delete window.google;
  });

  it('fits the button to its container and forwards credentials', fakeAsync(() => {
    installGoogle();
    const onCredential = jest.fn();
    service.renderButton(container, onCredential);
    flushMicrotasks();
    expect(window.google!.accounts.id.renderButton).toHaveBeenCalledWith(
      container,
      expect.objectContaining({ width: 288 })
    );
    const initialize = window.google!.accounts.id.initialize as jest.Mock;
    initialize.mock.calls[0][0].callback({ credential: 'google-token' });
    expect(onCredential).toHaveBeenCalledWith('google-token');
    container.remove();
    initialize.mock.calls[0][0].callback({ credential: 'late-token' });
    expect(onCredential).toHaveBeenCalledTimes(1);
  }));

  it('waits for an existing script to finish loading', fakeAsync(() => {
    const script = document.createElement('script');
    script.src = 'https://accounts.google.com/gsi/client';
    document.head.appendChild(script);
    service.renderButton(container, jest.fn());
    flushMicrotasks();
    expect(document.querySelectorAll(scriptSelector)).toHaveLength(1);
    installGoogle();
    script.dispatchEvent(new Event('load'));
    flushMicrotasks();
    expect(window.google!.accounts.id.renderButton).toHaveBeenCalledTimes(1);
  }));

  it('reports timeout and allows a later retry', fakeAsync(() => {
    const onError = jest.fn();
    service.renderButton(container, jest.fn(), onError);
    tick(10000);
    expect(onError).toHaveBeenCalledTimes(1);
    expect(document.querySelector(scriptSelector)).toBeNull();
    service.renderButton(container, jest.fn(), onError);
    installGoogle();
    document.querySelector(scriptSelector)!.dispatchEvent(new Event('load'));
    flushMicrotasks();
    expect(window.google!.accounts.id.renderButton).toHaveBeenCalledTimes(1);
    expect(onError).toHaveBeenCalledTimes(1);
  }));

  it('does not render after navigation removes the container', fakeAsync(() => {
    installGoogle();
    service.renderButton(container, jest.fn());
    container.remove();
    flushMicrotasks();
    expect(window.google!.accounts.id.renderButton).not.toHaveBeenCalled();
  }));
  it('uses the latest mode while the SDK is loading and initializes only once', fakeAsync(() => {
    service.renderButton(container, jest.fn(), jest.fn(), 'login');
    const onCredential = jest.fn();
    service.renderButton(container, onCredential, jest.fn(), 'register');
    installGoogle();
    document.querySelector(scriptSelector)!.dispatchEvent(new Event('load'));
    flushMicrotasks();
    expect(window.google!.accounts.id.renderButton).toHaveBeenCalledTimes(1);
    expect(window.google!.accounts.id.renderButton).toHaveBeenLastCalledWith(
      container,
      expect.objectContaining({ text: 'signup_with', locale: 'es' })
    );
    const nextCredential = jest.fn();
    service.renderButton(container, nextCredential, jest.fn(), 'login');
    flushMicrotasks();
    expect(window.google!.accounts.id.initialize).toHaveBeenCalledTimes(1);
    expect(window.google!.accounts.id.renderButton).toHaveBeenLastCalledWith(
      container,
      expect.objectContaining({ text: 'signin_with', locale: 'es' })
    );
    (window.google!.accounts.id.initialize as jest.Mock).mock.calls[0][0].callback({
      credential: 'token',
    });
    expect(nextCredential).toHaveBeenCalledWith('token');
    expect(onCredential).not.toHaveBeenCalled();
  }));
});
