import { CommonModule } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { take, timer } from 'rxjs';
import { FULL_ROUTES } from '../../../../core/constants';
import { ButtonComponent } from '../../../../shared/components/button';
import { AuthStore } from '../../store/auth.store';

type VerificationStatus = 'waiting' | 'verifying' | 'verified' | 'failed';

const RESEND_COOLDOWN_SECONDS = 60;
const LOGIN_REDIRECT_DELAY_MS = 2500;

@Component({
  selector: 'app-email-verification',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink, ButtonComponent],
  templateUrl: './email-verification.component.html',
  styleUrl: './email-verification.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EmailVerificationComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly authStore = inject(AuthStore);
  private readonly destroyRef = inject(DestroyRef);

  readonly isLoading = this.authStore.isLoading;
  readonly error = this.authStore.error;
  readonly status = signal<VerificationStatus>('waiting');
  readonly resendCountdown = signal(0);
  readonly notification = signal('Cuenta creada. Enviamos un enlace de confirmación a tu correo.');
  readonly email = signal(this.authStore.pendingVerificationEmail());
  readonly maskedEmail = computed(() => this.maskEmail(this.email()));
  readonly loginRoute = FULL_ROUTES.LOGIN;

  readonly emailForm = this.fb.nonNullable.group({
    email: [this.email() ?? '', [Validators.required, Validators.email]],
  });

  async ngOnInit(): Promise<void> {
    const token = this.route.snapshot.queryParamMap.get('token');
    if (token) {
      await this.confirmEmail(token);
      return;
    }
    if (this.email()) {
      this.startResendCountdown();
    }
  }

  async resendEmail(): Promise<void> {
    if (this.resendCountdown() > 0 || this.emailForm.invalid) {
      this.emailForm.markAllAsTouched();
      return;
    }

    const email = this.emailForm.getRawValue().email.trim();
    const succeeded = await this.authStore.resendVerification({ email });
    if (!succeeded) {
      return;
    }

    this.email.set(email);
    this.status.set('waiting');
    this.notification.set(
      'Enviamos un nuevo enlace de confirmación. Revisa también tu carpeta de spam.'
    );
    this.startResendCountdown();
  }

  private async confirmEmail(token: string): Promise<void> {
    this.status.set('verifying');
    const succeeded = await this.authStore.verifyEmail({ token });
    if (!succeeded) {
      this.status.set('failed');
      return;
    }

    this.status.set('verified');
    await this.removeTokenFromUrl();
    timer(LOGIN_REDIRECT_DELAY_MS)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => void this.router.navigateByUrl(FULL_ROUTES.LOGIN));
  }

  private removeTokenFromUrl(): Promise<boolean> {
    return this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { token: null },
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
  }

  private startResendCountdown(): void {
    timer(0, 1000)
      .pipe(take(RESEND_COOLDOWN_SECONDS + 1), takeUntilDestroyed(this.destroyRef))
      .subscribe(elapsed => this.resendCountdown.set(RESEND_COOLDOWN_SECONDS - elapsed));
  }

  private maskEmail(email: string | null): string {
    if (!email) {
      return '';
    }
    const [localPart, domain] = email.split('@');
    const visibleCharacters = localPart.slice(0, Math.min(2, localPart.length));
    const hiddenCharacters = '*'.repeat(Math.max(1, localPart.length - visibleCharacters.length));
    return `${visibleCharacters}${hiddenCharacters}@${domain}`;
  }
}
