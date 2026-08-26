export const ROUTES = {
  AUTH: {
    ROOT: 'auth',
    LOGIN: 'login',
    REGISTER: 'register',
    FORGOT_PASSWORD: 'forgot-password',
    RESET_PASSWORD: 'reset-password',
    CHANGE_PASSWORD: 'change-password',
  },
  WELCOME: 'welcome',
  WORKSPACE: {
    ROOT: 'workspace',
    SELECT: 'select',
    CHAT: 'chat',
  },
  CHAT: {
    ROOT: 'chat',
  },
} as const;

export const FULL_ROUTES = {
  LOGIN: `/${ROUTES.AUTH.ROOT}/${ROUTES.AUTH.LOGIN}`,
  REGISTER: `/${ROUTES.AUTH.ROOT}/${ROUTES.AUTH.REGISTER}`,
  FORGOT_PASSWORD: `/${ROUTES.AUTH.ROOT}/${ROUTES.AUTH.FORGOT_PASSWORD}`,
  CHANGE_PASSWORD: `/${ROUTES.AUTH.ROOT}/${ROUTES.AUTH.CHANGE_PASSWORD}`,
  WELCOME: `/${ROUTES.WELCOME}`,
  WORKSPACE_SELECT: `/${ROUTES.WORKSPACE.ROOT}/${ROUTES.WORKSPACE.SELECT}`,
  WORKSPACE_CHAT: `/${ROUTES.WORKSPACE.ROOT}/${ROUTES.WORKSPACE.CHAT}`,
} as const;
