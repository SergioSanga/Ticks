import { Component, ChangeDetectionStrategy, inject, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatDividerModule } from '@angular/material/divider';
import { RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { ButtonComponent } from '../../../../shared/components/button';
import { AuthActions } from '../../../../store/actions/auth.actions';
import { selectAuthIsLoading, selectAuthError } from '../../../../store/selectors/auth.selectors';
import { AuthProvider } from '../../../../models';
import { AuthService } from '../../services/auth.service';
import { usernameAvailableValidator } from '../../../../shared/validators/username-available.validator';
import {
  PASSWORDS_MISMATCH,
  passwordsMatchValidator,
} from '../../../../shared/validators/passwords-match.validator';
import { ConfirmPasswordErrorStateMatcher } from '../../../../shared/validators/confirm-password-error-state.matcher';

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
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatIconModule,
    MatCheckboxModule,
    MatProgressSpinnerModule,
    MatDividerModule,
    RouterLink,
    ButtonComponent,
  ],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LoginComponent {
  private readonly fb = inject(FormBuilder);
  private readonly store = inject(Store);
  private readonly authService = inject(AuthService);

  readonly isLoading = this.store.selectSignal(selectAuthIsLoading);
  readonly error = this.store.selectSignal(selectAuthError);

  readonly mode = signal<AuthMode>('login');
  readonly showPassword = signal(false);
  readonly showConfirmPassword = signal(false);

  readonly isLoginMode = computed(() => this.mode() === 'login');
  readonly isRegisterMode = computed(() => this.mode() === 'register');
  readonly checkingUsername = computed(
    () => this.registerForm.get(RegisterControl.Username)?.pending ?? false
  );

  readonly passwordsMismatchError = PASSWORDS_MISMATCH;
  readonly confirmPasswordMatcher = new ConfirmPasswordErrorStateMatcher();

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
    this.store.dispatch(AuthActions.clearError());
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
      this.store.dispatch(AuthActions.login({ request: { email, password } }));
    } else {
      const { name, username, email, password } = this.registerForm.value;
      this.store.dispatch(AuthActions.register({ request: { name, username, email, password } }));
    }
  }

  onSocialLogin(provider: AuthProvider): void {
    this.store.dispatch(AuthActions.socialLogin({ provider }));
  }

  hasError(form: FormGroup, field: string, error: string): boolean {
    const control = form.get(field);
    return control ? control.hasError(error) && control.touched : false;
  }
}
