import { HttpInterceptorFn } from '@angular/common/http';
import { STORAGE_KEYS } from '../constants';
import { environment } from '../../../environments/environment';

export const isApiRequest = (url: string): boolean =>
  url === environment.apiUrl || url.startsWith(`${environment.apiUrl}/`);

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const token = localStorage.getItem(STORAGE_KEYS.AUTH_TOKEN);

  if (token && isApiRequest(req.url)) {
    const cloned = req.clone({
      setHeaders: {
        Authorization: `Bearer ${token}`,
      },
    });
    return next(cloned);
  }

  return next(req);
};
