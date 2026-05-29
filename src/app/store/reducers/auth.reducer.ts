import { createReducer, on } from '@ngrx/store';
import { AuthActions } from '../actions/auth.actions';
import { AuthState, initialAuthState } from '../state/auth.state';
import { User, UserStatus } from '../../models';

const mapAuthResponseToUser = (response: {
  userId: string;
  email: string;
  username: string;
  name: string;
}): User => ({
  id: response.userId,
  email: response.email,
  username: response.username,
  name: response.name,
  status: UserStatus.ONLINE,
  createdAt: new Date().toISOString(),
  updatedAt: new Date().toISOString(),
});

export const authReducer = createReducer(
  initialAuthState,

  on(
    AuthActions.login,
    AuthActions.register,
    AuthActions.socialLogin,
    (state): AuthState => ({
      ...state,
      isLoading: true,
      error: null,
    })
  ),

  on(
    AuthActions.loginSuccess,
    AuthActions.socialLoginSuccess,
    (state, { response }): AuthState => ({
      ...state,
      user: mapAuthResponseToUser(response),
      isAuthenticated: true,
      isLoading: false,
      error: null,
    })
  ),

  on(
    AuthActions.registerSuccess,
    (state): AuthState => ({
      ...state,
      isLoading: false,
      error: null,
    })
  ),

  on(
    AuthActions.loginFailure,
    AuthActions.registerFailure,
    AuthActions.socialLoginFailure,
    AuthActions.refreshTokenFailure,
    (state, { error }): AuthState => ({
      ...state,
      isLoading: false,
      error,
    })
  ),

  on(
    AuthActions.logout,
    (state): AuthState => ({
      ...state,
      isLoading: true,
    })
  ),

  on(
    AuthActions.logoutSuccess,
    (): AuthState => ({
      ...initialAuthState,
    })
  ),

  on(
    AuthActions.refreshToken,
    (state): AuthState => ({
      ...state,
      isLoading: true,
    })
  ),

  on(
    AuthActions.refreshTokenSuccess,
    (state, { response }): AuthState => ({
      ...state,
      user: mapAuthResponseToUser(response),
      isAuthenticated: true,
      isLoading: false,
    })
  ),

  on(
    AuthActions.forgotPassword,
    (state): AuthState => ({
      ...state,
      isLoading: true,
      error: null,
      challengeToken: null,
    })
  ),

  on(
    AuthActions.forgotPasswordSuccess,
    (state, { challengeToken }): AuthState => ({
      ...state,
      isLoading: false,
      error: null,
      challengeToken,
    })
  ),

  on(
    AuthActions.forgotPasswordFailure,
    (state, { error }): AuthState => ({
      ...state,
      isLoading: false,
      error,
    })
  ),

  on(
    AuthActions.verifyResetCode,
    (state): AuthState => ({
      ...state,
      isLoading: true,
      error: null,
    })
  ),

  on(
    AuthActions.verifyResetCodeSuccess,
    (state): AuthState => ({
      ...state,
      isLoading: false,
      error: null,
    })
  ),

  on(
    AuthActions.verifyResetCodeFailure,
    (state, { error }): AuthState => ({
      ...state,
      isLoading: false,
      error,
    })
  ),

  on(
    AuthActions.resetPassword,
    (state): AuthState => ({
      ...state,
      isLoading: true,
      error: null,
    })
  ),

  on(
    AuthActions.resetPasswordSuccess,
    (state): AuthState => ({
      ...state,
      isLoading: false,
      error: null,
      challengeToken: null,
    })
  ),

  on(
    AuthActions.resetPasswordFailure,
    (state, { error }): AuthState => ({
      ...state,
      isLoading: false,
      error,
    })
  ),

  on(
    AuthActions.changePassword,
    (state): AuthState => ({
      ...state,
      isLoading: true,
      error: null,
    })
  ),

  on(
    AuthActions.changePasswordSuccess,
    (state): AuthState => ({
      ...state,
      isLoading: false,
      error: null,
    })
  ),

  on(
    AuthActions.changePasswordFailure,
    (state, { error }): AuthState => ({
      ...state,
      isLoading: false,
      error,
    })
  ),

  on(
    AuthActions.clearError,
    (state): AuthState => ({
      ...state,
      error: null,
    })
  )
);
