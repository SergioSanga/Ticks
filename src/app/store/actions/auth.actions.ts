import { createActionGroup, emptyProps, props } from '@ngrx/store';
import {
  AuthProvider,
  AuthResponse,
  ChangePasswordRequest,
  ForgotPasswordRequest,
  LoginRequest,
  RegisterRequest,
  ResetPasswordRequest,
  VerifyResetCodeRequest,
} from '../../models';
import { User } from '../../models';

export const AuthActions = createActionGroup({
  source: 'Auth',
  events: {
    Login: props<{ request: LoginRequest }>(),
    'Login Success': props<{ response: AuthResponse }>(),
    'Login Failure': props<{ error: string }>(),

    Register: props<{ request: RegisterRequest }>(),
    'Register Success': props<{ user: User }>(),
    'Register Failure': props<{ error: string }>(),

    'Social Login': props<{ provider: AuthProvider }>(),
    'Social Login Success': props<{ response: AuthResponse }>(),
    'Social Login Failure': props<{ error: string }>(),

    Logout: emptyProps(),
    'Logout Success': emptyProps(),

    'Refresh Token': emptyProps(),
    'Refresh Token Success': props<{ response: AuthResponse }>(),
    'Refresh Token Failure': props<{ error: string }>(),

    'Forgot Password': props<{ request: ForgotPasswordRequest }>(),
    'Forgot Password Success': props<{ challengeToken: string }>(),
    'Forgot Password Failure': props<{ error: string }>(),

    'Verify Reset Code': props<{ request: VerifyResetCodeRequest }>(),
    'Verify Reset Code Success': emptyProps(),
    'Verify Reset Code Failure': props<{ error: string }>(),

    'Reset Password': props<{ request: ResetPasswordRequest }>(),
    'Reset Password Success': emptyProps(),
    'Reset Password Failure': props<{ error: string }>(),

    'Change Password': props<{ request: ChangePasswordRequest }>(),
    'Change Password Success': emptyProps(),
    'Change Password Failure': props<{ error: string }>(),

    'Clear Error': emptyProps(),
  },
});
