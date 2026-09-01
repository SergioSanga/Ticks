import { HttpErrorResponse } from '@angular/common/http';

export const toErrorMessage = (error: unknown): string =>
  error instanceof HttpErrorResponse ? (error.error?.message ?? error.message) : String(error);
