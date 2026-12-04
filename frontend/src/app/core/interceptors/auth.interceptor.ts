import { HttpInterceptorFn } from '@angular/common/http';
import { getAccessToken } from '../auth-storage';
import { environment } from '../../../environments/environment';

export const isApiRequest = (url: string): boolean =>
  url === environment.apiUrl || url.startsWith(`${environment.apiUrl}/`);

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const token = getAccessToken();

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
