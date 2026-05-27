import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { AuthProvider, AuthResponse, LoginRequest, RegisterRequest } from '../../models';
import { User } from '../../models';

export const AuthActions = createActionGroup({
  source: 'Auth',
  events: {
    'Login': props<{ request: LoginRequest }>(),
    'Login Success': props<{ response: AuthResponse }>(),
    'Login Failure': props<{ error: string }>(),

    'Register': props<{ request: RegisterRequest }>(),
    'Register Success': props<{ user: User }>(),
    'Register Failure': props<{ error: string }>(),

    'Social Login': props<{ provider: AuthProvider }>(),
    'Social Login Success': props<{ response: AuthResponse }>(),
    'Social Login Failure': props<{ error: string }>(),

    'Logout': emptyProps(),
    'Logout Success': emptyProps(),

    'Refresh Token': emptyProps(),
    'Refresh Token Success': props<{ response: AuthResponse }>(),
    'Refresh Token Failure': props<{ error: string }>(),

    'Clear Error': emptyProps(),
  },
});
