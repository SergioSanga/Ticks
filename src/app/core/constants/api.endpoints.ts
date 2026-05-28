export const API_ENDPOINTS = {
  AUTH: {
    LOGIN: '/auth/login',
    REGISTER: '/auth/register',
    LOGOUT: '/auth/logout',
    REFRESH: '/auth/refresh',
    FORGOT_PASSWORD: '/auth/forgot-password',
    RESET_PASSWORD: '/auth/reset-password',
    ME: '/auth/me',
  },
  USERS: {
    ROOT: '/users',
    PROFILE: '/users/profile',
    CHECK_USERNAME: '/users/check-username',
  },
  WORKSPACES: {
    ROOT: '/workspaces',
  },
} as const;
