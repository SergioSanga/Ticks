import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap, provideRouter } from '@angular/router';
import { FULL_ROUTES } from '../../../../core/constants';
import { AuthStore } from '../../store/auth.store';
import { EmailVerificationComponent } from './email-verification.component';

describe('EmailVerificationComponent', () => {
  const verifyEmail = jest.fn();
  const resendVerification = jest.fn();

  async function configure(token: string | null, pendingEmail: string | null): Promise<void> {
    await TestBed.configureTestingModule({
      imports: [EmailVerificationComponent],
      providers: [
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: { queryParamMap: convertToParamMap(token ? { token } : {}) },
          },
        },
        {
          provide: AuthStore,
          useValue: {
            isLoading: signal(false),
            error: signal<string | null>(null),
            pendingVerificationEmail: signal(pendingEmail),
            verifyEmail,
            resendVerification,
          },
        },
      ],
    }).compileComponents();
  }

  beforeEach(() => {
    verifyEmail.mockReset();
    resendVerification.mockReset();
  });

  it('should show the registration confirmation and masked email', async () => {
    await configure(null, 'user@example.com');
    const fixture = TestBed.createComponent(EmailVerificationComponent);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Cuenta creada');
    expect(fixture.nativeElement.textContent).toContain('us**@example.com');
  });

  it('should verify a token and show the success state', async () => {
    await configure('valid-token', 'user@example.com');
    verifyEmail.mockResolvedValue(true);
    const fixture = TestBed.createComponent(EmailVerificationComponent);
    const router = TestBed.inject(Router);
    jest.spyOn(router, 'navigate').mockResolvedValue(true);

    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(verifyEmail).toHaveBeenCalledWith({ token: 'valid-token' });
    expect(fixture.nativeElement.textContent).toContain('Correo confirmado');
  });

  it('should allow requesting a new link after verification fails', async () => {
    await configure('expired-token', 'user@example.com');
    verifyEmail.mockResolvedValue(false);
    resendVerification.mockResolvedValue(true);
    const fixture = TestBed.createComponent(EmailVerificationComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('No pudimos confirmar el correo');

    await fixture.componentInstance.resendEmail();

    expect(resendVerification).toHaveBeenCalledWith({ email: 'user@example.com' });
    expect(fixture.componentInstance.status()).toBe('waiting');
  });

  it('should expose the login route', async () => {
    await configure(null, null);
    const fixture = TestBed.createComponent(EmailVerificationComponent);
    expect(fixture.componentInstance.loginRoute).toBe(FULL_ROUTES.LOGIN);
  });
});
