import { ROUTES } from './constants/routes';

export const RETURN_URL_PARAM = 'returnUrl';

export const toSafeReturnUrl = (value: string | null | undefined): string | null => {
  if (!value || !value.startsWith('/') || value.startsWith('//') || value.includes('\\')) {
    return null;
  }
  if (value === `/${ROUTES.AUTH.ROOT}` || value.startsWith(`/${ROUTES.AUTH.ROOT}/`)) {
    return null;
  }
  return value;
};
