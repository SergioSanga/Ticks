export interface LoginRequest {
  email: string;
  password: string;
}

export interface RegisterRequest {
  username: string;
  email: string;
  password: string;
  name: string;
}

export interface VerifyEmailRequest {
  token: string;
}

export interface ResendVerificationRequest {
  email: string;
}

export interface AuthResponse {
  mfaChallengeToken?: null;
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
  userId: string;
  email: string;
  username: string;
  name: string;
}

export interface MfaChallengeResponse {
  mfaChallengeToken: string;
}

export type LoginResponse = AuthResponse | MfaChallengeResponse;

export const isMfaChallenge = (response: LoginResponse): response is MfaChallengeResponse =>
  typeof response.mfaChallengeToken === 'string' && response.mfaChallengeToken.length > 0;

export interface RefreshTokenRequest {
  refreshToken: string;
}

export interface LogoutRequest {
  refreshToken: string;
}

export interface ForgotPasswordRequest {
  email: string;
}

export interface ResetChallengeResponse {
  challengeToken: string | null;
}

export interface VerifyResetCodeRequest {
  challengeToken: string;
  code: string;
}

export interface ResetPasswordRequest {
  challengeToken: string;
  newPassword: string;
}

export type AuthProvider = 'google';

export interface GoogleAuthRequest {
  token: string;
}

export interface ChangePasswordRequest {
  currentPassword: string;
  newPassword: string;
}

export interface UsernameAvailabilityResponse {
  available: boolean;
}
