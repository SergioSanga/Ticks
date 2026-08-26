import {
  Component,
  ChangeDetectionStrategy,
  inject,
  signal,
  computed,
  AfterViewInit,
  viewChild,
  ElementRef,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ButtonComponent } from '../../../../shared/components/button';
import { AuthStore } from '../../store/auth.store';
import { AuthService } from '../../services/auth.service';
import { GoogleSignInService } from '../../services/google-sign-in.service';
import { usernameAvailableValidator } from '../../../../shared/validators/username-available.validator';
import {
  PASSWORDS_MISMATCH,
  passwordsMatchValidator,
} from '../../../../shared/validators/passwords-match.validator';

type AuthMode = 'login' | 'register';

const RegisterControl = {
  Name: 'name',
  Username: 'username',
  Email: 'email',
  Password: 'password',
  ConfirmPassword: 'confirmPassword',
} as const;

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink, ButtonComponent],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LoginComponent implements AfterViewInit {
  private readonly fb = inject(FormBuilder);
  private readonly authService = inject(AuthService);
  private readonly authStore = inject(AuthStore);
  private readonly googleSignIn = inject(GoogleSignInService);

  readonly googleButtonRef = viewChild<ElementRef<HTMLDivElement>>('googleButton');
  readonly googleEnabled = this.googleSignIn.enabled;

  readonly isLoading = this.authStore.isLoading;
  readonly error = this.authStore.error;

  readonly mode = signal<AuthMode>('login');
  readonly showPassword = signal(false);
  readonly showConfirmPassword = signal(false);

  readonly isLoginMode = computed(() => this.mode() === 'login');
  readonly isRegisterMode = computed(() => this.mode() === 'register');
  readonly checkingUsername = computed(
    () => this.registerForm.get(RegisterControl.Username)?.pending ?? false
  );

  readonly passwordsMismatchError = PASSWORDS_MISMATCH;

  readonly loginForm: FormGroup = this.fb.group({
    email: ['', [Validators.required]],
    password: ['', [Validators.required, Validators.minLength(8)]],
    rememberMe: [false],
  });

  readonly registerForm: FormGroup = this.fb.group(
    {
      [RegisterControl.Name]: [
        '',
        [Validators.required, Validators.minLength(2), Validators.maxLength(100)],
      ],
      [RegisterControl.Username]: [
        '',
        [
          Validators.required,
          Validators.minLength(3),
          Validators.maxLength(50),
          Validators.pattern(/^[a-zA-Z0-9_-]+$/),
        ],
        [usernameAvailableValidator(this.authService)],
      ],
      [RegisterControl.Email]: [
        '',
        [Validators.required, Validators.email, Validators.maxLength(255)],
      ],
      [RegisterControl.Password]: [
        '',
        [Validators.required, Validators.minLength(8), Validators.maxLength(128)],
      ],
      [RegisterControl.ConfirmPassword]: ['', [Validators.required]],
    },
    {
      validators: passwordsMatchValidator(
        RegisterControl.Password,
        RegisterControl.ConfirmPassword
      ),
    }
  );

  get activeForm(): FormGroup {
    return this.isLoginMode() ? this.loginForm : this.registerForm;
  }

  setMode(mode: AuthMode): void {
    this.mode.set(mode);
    this.authStore.clearError();
  }

  togglePasswordVisibility(): void {
    this.showPassword.update(v => !v);
  }

  toggleConfirmPasswordVisibility(): void {
    this.showConfirmPassword.update(v => !v);
  }

  onSubmit(): void {
    if (this.activeForm.invalid) {
      this.activeForm.markAllAsTouched();
      return;
    }

    if (this.isLoginMode()) {
      const { email, password } = this.loginForm.value;
      void this.authStore.login({ email, password });
    } else {
      const { name, username, email, password } = this.registerForm.value;
      void this.authStore.register({ name, username, email, password });
    }
  }

  onSocialLogin(idToken: string): void {
    void this.authStore.socialLogin(idToken);
  }

  ngAfterViewInit(): void {
    const container = this.googleButtonRef()?.nativeElement;
    if (!container) {
      return;
    }
    this.googleSignIn.renderButton(container, idToken => this.onSocialLogin(idToken));
  }

  hasError(form: FormGroup, field: string, error: string): boolean {
    const control = form.get(field);
    return control ? control.hasError(error) && control.touched : false;
  }

  isInvalid(form: FormGroup, field: string): boolean {
    const control = form.get(field);
    return control ? control.invalid && control.touched : false;
  }
}
