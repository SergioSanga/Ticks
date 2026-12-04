import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthStore } from '../../store/auth.store';
import { PasswordResetStepperComponent } from './password-reset-stepper.component';

describe('PasswordResetStepperComponent', () => {
  const authStore = {
    isLoading: signal(false),
    error: signal<string | null>(null),
    challengeToken: signal<string | null>('challenge'),
    clearError: jest.fn(),
    forgotPassword: jest.fn(),
    verifyResetCode: jest.fn(),
    resetPassword: jest.fn(),
  };

  beforeEach(async () => {
    jest.resetAllMocks();
    authStore.isLoading.set(false);
    authStore.error.set(null);
    authStore.challengeToken.set('challenge');
    await TestBed.configureTestingModule({
      imports: [PasswordResetStepperComponent],
      providers: [provideRouter([]), { provide: AuthStore, useValue: authStore }],
    }).compileComponents();
  });

  it('removes a deleted digit from the submitted code', () => {
    const fixture = TestBed.createComponent(PasswordResetStepperComponent);
    const component = fixture.componentInstance;
    component.currentStep.set(2);
    component.codeValues.set(['1', '2', '3', '4', '5', '6']);
    fixture.detectChanges();
    const input: HTMLInputElement = fixture.nativeElement.querySelector('#code-5');

    input.value = '';
    input.dispatchEvent(new Event('input'));

    expect(component.codeValues()[5]).toBe('');
    expect(component.isCodeComplete()).toBe(false);
  });

  it('does not submit a code automatically after typing the last digit', async () => {
    const fixture = TestBed.createComponent(PasswordResetStepperComponent);
    fixture.componentInstance.currentStep.set(2);
    fixture.componentInstance.codeValues.set(['1', '2', '3', '4', '5', '']);
    fixture.detectChanges();
    const input: HTMLInputElement = fixture.nativeElement.querySelector('#code-5');
    input.value = '6';
    input.dispatchEvent(new Event('input'));
    await fixture.whenStable();

    expect(authStore.verifyResetCode).not.toHaveBeenCalled();
  });

  it('shows confirmation after a successful password reset', async () => {
    authStore.resetPassword.mockResolvedValue(true);
    const fixture = TestBed.createComponent(PasswordResetStepperComponent);
    const component = fixture.componentInstance;
    component.currentStep.set(3);
    component.passwordForm.setValue({ newPassword: 'NewPass123!', confirmPassword: 'NewPass123!' });

    await component.onPasswordSubmit();
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Contraseña actualizada');
    expect(fixture.nativeElement.querySelector('#reset-new-password')).toBeNull();
  });

  it('keeps the password form available after a server error', async () => {
    authStore.resetPassword.mockResolvedValue(false);
    const fixture = TestBed.createComponent(PasswordResetStepperComponent);
    const component = fixture.componentInstance;
    component.currentStep.set(3);
    component.passwordForm.setValue({ newPassword: 'NewPass123!', confirmPassword: 'NewPass123!' });

    await component.onPasswordSubmit();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('#reset-new-password')).not.toBeNull();
  });

  it('does not submit passwords that differ', async () => {
    const component = TestBed.createComponent(PasswordResetStepperComponent).componentInstance;
    component.currentStep.set(3);
    component.passwordForm.setValue({
      newPassword: 'NewPass123!',
      confirmPassword: 'Different123!',
    });

    await component.onPasswordSubmit();

    expect(authStore.resetPassword).not.toHaveBeenCalled();
  });

  it('clears old digits when a shorter code is pasted', () => {
    const component = TestBed.createComponent(PasswordResetStepperComponent).componentInstance;
    component.codeValues.set(['1', '2', '3', '4', '5', '6']);

    component.onCodePaste({
      preventDefault: jest.fn(),
      clipboardData: { getData: () => '98' },
    } as unknown as ClipboardEvent);

    expect(component.codeValues()).toEqual(['9', '8', '', '', '', '']);
    expect(component.isCodeComplete()).toBe(false);
  });

  it('waits before resending and clears the previous code after a new request', async () => {
    jest.useFakeTimers();
    authStore.forgotPassword.mockResolvedValue(true);
    const fixture = TestBed.createComponent(PasswordResetStepperComponent);
    const component = fixture.componentInstance;
    component.emailForm.setValue({ email: 'jane@example.com' });
    try {
      await component.onEmailSubmit();
      expect(component.currentStep()).toBe(2);
      expect(component.resendCountdown()).toBe(60);

      await component.onEmailSubmit();
      expect(authStore.forgotPassword).toHaveBeenCalledTimes(1);

      jest.advanceTimersByTime(60000);
      component.codeValues.set(['1', '2', '3', '4', '5', '6']);
      await component.onEmailSubmit();
      expect(authStore.forgotPassword).toHaveBeenCalledTimes(2);
      expect(component.isCodeComplete()).toBe(false);
    } finally {
      fixture.destroy();
      jest.useRealTimers();
    }
  });
});
