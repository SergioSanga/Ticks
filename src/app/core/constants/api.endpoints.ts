export const API_ENDPOINTS = {
  AUTH: {
    LOGIN: '/auth/login',
    REGISTER: '/auth/register',
    LOGOUT: '/auth/logout',
    REFRESH: '/auth/refresh',
    OAUTH2_GOOGLE: '/auth/oauth2/google',
    FORGOT_PASSWORD: '/auth/forgot-password',
    VERIFY_RESET_CODE: '/auth/verify-reset-code',
    RESET_PASSWORD: '/auth/reset-password',
  },
  USERS: {
    ROOT: '/users',
    PROFILE: '/users/profile',
    ME: '/users/me',
    CHECK_USERNAME: '/users/check-username',
    ME_USERNAME: '/users/me/username',
    ME_PASSWORD: '/users/me/password',
    ME_STATUS: '/users/me/status',
  },
  WORKSPACES: {
    ROOT: '/workspaces',
    CREATE: '/workspaces',
    BY_ID: '/workspaces',
    INVITE: '/workspaces/invite',
    JOIN: '/workspaces/join',
  },
} as const;
