import { TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { provideRouter } from '@angular/router';
import { ReactiveFormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
import { LoginComponent } from './login.component';
import { AuthService } from '../../services/auth.service';

describe('LoginComponent', () => {
  const storeStub = {
    selectSignal: () => signal(null),
    dispatch: jest.fn(),
  };

  const authServiceStub = {
    checkUsername: () => Promise.resolve({ available: true }),
  };

  beforeEach(async () => {
    storeStub.dispatch.mockClear();
    await TestBed.configureTestingModule({
      imports: [LoginComponent, ReactiveFormsModule],
      providers: [
        provideRouter([]),
        { provide: Store, useValue: storeStub },
        { provide: AuthService, useValue: authServiceStub },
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
  });

  it('should switch to register mode', () => {
    const fixture = create();
    fixture.componentInstance.setMode('register');
    fixture.detectChanges();
    expect(fixture.componentInstance.isRegisterMode()).toBe(true);
    expect(fixture.nativeElement.querySelector('#reg-confirm-password')).not.toBeNull();
  });

  it('should toggle password visibility', () => {
    const fixture = create();
    expect(fixture.componentInstance.showPassword()).toBe(false);
    fixture.componentInstance.togglePasswordVisibility();
    expect(fixture.componentInstance.showPassword()).toBe(true);
  });

  it('should not dispatch login when the form is invalid', () => {
    const fixture = create();
    fixture.componentInstance.onSubmit();
    expect(storeStub.dispatch).not.toHaveBeenCalled();
  });

  it('should dispatch login action with valid credentials', () => {
    const fixture = create();
    const form = fixture.componentInstance.loginForm;
    form.patchValue({ email: 'user@test.com', password: 'password123' });
    fixture.componentInstance.onSubmit();
    expect(storeStub.dispatch).toHaveBeenCalled();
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
