import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { environment } from '../../../environments/environment';
import { I18nService } from '../services/i18n.service';

const DEFAULT_LANGUAGE = 'en';

export const languageInterceptor: HttpInterceptorFn = (req, next) => {
  if (!req.url.startsWith(environment.apiUrl)) {
    return next(req);
  }

  const i18nService = inject(I18nService);
  const language = i18nService.currentLanguage() ?? DEFAULT_LANGUAGE;

  return next(
    req.clone({
      setHeaders: {
        'Accept-Language': language,
      },
    })
  );
};
