import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { LoginComponent } from './login.component';
import { AuthService } from '../../services/auth.service';
import { AuthResponse } from '../../../../models';
import { AuthStore } from '../../store/auth.store';

describe('LoginComponent', () => {
  let authService: { login: jest.Mock; register: jest.Mock; checkUsername: jest.Mock };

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
    authService = {
      login: jest.fn(),
      register: jest.fn(),
      checkUsername: () => throwError(() => new Error('unavailable')),
    };

    await TestBed.configureTestingModule({
      imports: [LoginComponent],
      providers: [provideRouter([]), { provide: AuthService, useValue: authService }],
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
    expect(authService.login).toHaveBeenCalledWith({
      email: 'user@test.com',
      password: 'password123',
    });
    expect(store.isAuthenticated()).toBe(true);
    expect(store.user()?.name).toBe('User');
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
