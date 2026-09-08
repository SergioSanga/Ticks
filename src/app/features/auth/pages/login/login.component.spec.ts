import { TestBed, fakeAsync, tick } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { of, Subject, throwError } from 'rxjs';
import { GoogleSignInService } from '../../services/google-sign-in.service';
import { LoginComponent } from './login.component';
import { AuthService } from '../../services/auth.service';
import { AuthResponse, UserStatus } from '../../../../models';
import { FULL_ROUTES, STORAGE_KEYS } from '../../../../core/constants';
import { AuthStore } from '../../store/auth.store';

describe('LoginComponent', () => {
  let authService: {
    login: jest.Mock;
    register: jest.Mock;
    checkUsername: jest.Mock;
    completeMfa: jest.Mock;
  };

  const authResponse: AuthResponse = {
    accessToken: 'access-token',
    refreshToken: 'refresh-token',
    expiresIn: 3600,
    userId: 'user-1',
    email: 'user@test.com',
    username: 'user',
    name: 'User',
  };

  beforeEach(async () => {
    sessionStorage.clear();
    authService = {
      login: jest.fn(),
      completeMfa: jest.fn(),
      register: jest.fn(),
      checkUsername: jest.fn(() => throwError(() => new Error('unavailable'))),
    };

    await TestBed.configureTestingModule({
      imports: [LoginComponent],
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: authService },
        { provide: GoogleSignInService, useValue: { enabled: true, renderButton: jest.fn() } },
      ],
    }).compileComponents();
  });

  function create() {
    const fixture = TestBed.createComponent(LoginComponent);
    fixture.detectChanges();
    return fixture;
  }

  it('should create', () => {
    expect(create().componentInstance).toBeTruthy();
  });

  it('should start in login mode showing the login form', () => {
    const fixture = create();
    expect(fixture.componentInstance.isLoginMode()).toBe(true);
    expect(fixture.nativeElement.querySelector('#login-email')).not.toBeNull();
    expect(fixture.nativeElement.querySelector('.syn-icon-user')).not.toBeNull();
    expect(fixture.nativeElement.querySelector('.syn-icon-lock')).not.toBeNull();
  });

  it('should switch to register mode and clear the error', async () => {
    authService.login.mockReturnValue(throwError(() => new Error('invalid credentials')));
    const fixture = create();
    const store = TestBed.inject(AuthStore);
    fixture.componentInstance.loginForm.patchValue({
      email: 'user@test.com',
      password: 'password123',
    });
    fixture.componentInstance.onSubmit();
    await fixture.whenStable();
    expect(store.error()).toContain('invalid credentials');

    fixture.componentInstance.setMode('register');
    fixture.detectChanges();

    expect(fixture.componentInstance.isRegisterMode()).toBe(true);
    expect(fixture.nativeElement.querySelector('#reg-confirm-password')).not.toBeNull();
    expect(store.error()).toBeNull();
  });

  it('should toggle password visibility', () => {
    const fixture = create();
    expect(fixture.componentInstance.showPassword()).toBe(false);
    fixture.componentInstance.togglePasswordVisibility();
    fixture.detectChanges();
    expect(fixture.componentInstance.showPassword()).toBe(true);
    expect(fixture.nativeElement.querySelector('#login-password').type).toBe('text');
  });

  it('should not call the auth service when the form is invalid', () => {
    const fixture = create();
    fixture.componentInstance.onSubmit();
    expect(authService.login).not.toHaveBeenCalled();
  });

  it('should authenticate through the store on valid login', async () => {
    authService.login.mockReturnValue(of(authResponse));
    const fixture = create();
    fixture.componentInstance.loginForm.patchValue({
      email: 'user@test.com',
      password: 'password123',
    });

    fixture.componentInstance.onSubmit();
    await fixture.whenStable();

    const store = TestBed.inject(AuthStore);
    expect(authService.login).toHaveBeenCalledWith(
      {
        email: 'user@test.com',
        password: 'password123',
      },
      false
    );
    expect(store.isAuthenticated()).toBe(true);
    expect(store.user()?.name).toBe('User');
  });

  it('should continue registration on the email verification page', async () => {
    authService.register.mockReturnValue(
      of({
        id: 'user-1',
        email: 'new-user@test.com',
        username: 'new-user',
        name: 'New User',
        status: UserStatus.OFFLINE,
        createdAt: '2026-09-05T00:00:00Z',
        updatedAt: '2026-09-05T00:00:00Z',
      })
    );
    const fixture = create();
    const store = TestBed.inject(AuthStore);
    const router = TestBed.inject(Router);
    jest.spyOn(router, 'navigate').mockResolvedValue(true);

    const succeeded = await store.register({
      name: 'New User',
      username: 'new-user',
      email: 'new-user@test.com',
      password: 'password123',
    });

    expect(succeeded).toBe(true);
    expect(store.pendingVerificationEmail()).toBe('new-user@test.com');
    expect(sessionStorage.getItem(STORAGE_KEYS.PENDING_VERIFICATION_EMAIL)).toBe(
      'new-user@test.com'
    );
    expect(router.navigate).toHaveBeenCalledWith([FULL_ROUTES.VERIFY_EMAIL]);
    fixture.destroy();
  });

  it('should wait for username validation before submitting registration', fakeAsync(() => {
    const availability = new Subject<{ available: boolean }>();
    authService.checkUsername.mockReturnValue(availability);
    const fixture = create();
    const component = fixture.componentInstance;
    component.setMode('register');
    component.registerForm.patchValue({
      name: 'New User',
      username: 'new-user',
      email: 'new@test.com',
      password: 'password123',
      confirmPassword: 'password123',
    });
    tick(500);
    expect(component.checkingUsername()).toBe(true);
    component.onSubmit();
    expect(authService.register).not.toHaveBeenCalled();
    availability.next({ available: false });
    availability.complete();
    expect(component.checkingUsername()).toBe(false);
    expect(component.registerForm.invalid).toBe(true);
    fixture.destroy();
  }));

  it('waits for MFA before authenticating and preserves Remember me', async () => {
    authService.login.mockReturnValue(of({ mfaChallengeToken: 'pending-mfa' }));
    authService.completeMfa.mockReturnValue(of(authResponse));
    const fixture = create();
    const component = fixture.componentInstance;
    const store = TestBed.inject(AuthStore);
    const router = TestBed.inject(Router);
    jest.spyOn(router, 'navigate').mockResolvedValue(true);
    component.loginForm.patchValue({
      email: 'user@test.com',
      password: 'password123',
      rememberMe: false,
    });
    component.onSubmit();
    await fixture.whenStable();
    fixture.detectChanges();
    expect(store.isAuthenticated()).toBe(false);
    expect(router.navigate).not.toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain('Verificación en dos pasos');
    component.mfaForm.controls.code.setValue('123456');
    component.submitMfa();
    await fixture.whenStable();
    expect(authService.completeMfa).toHaveBeenCalledWith('pending-mfa', '123456', false);
    expect(store.isAuthenticated()).toBe(true);
    expect(store.mfaChallengeToken()).toBeNull();
  });

  it('should expose field errors only when touched', () => {
    const fixture = create();
    const form = fixture.componentInstance.loginForm;
    expect(fixture.componentInstance.hasError(form, 'email', 'required')).toBe(false);
    form.get('email')!.markAsTouched();
    expect(fixture.componentInstance.hasError(form, 'email', 'required')).toBe(true);
    expect(fixture.componentInstance.isInvalid(form, 'email')).toBe(true);
  });
});
