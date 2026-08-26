import { HttpErrorResponse } from '@angular/common/http';

export const buildInviteUrl = (code: string | null): string =>
  code ? `${window.location.origin}/workspace/join/${encodeURIComponent(code)}` : '';

export const formatMemberCountLabel = (count: number | null | undefined): string =>
  count === 1 ? '1 miembro' : `${count ?? 0} miembros`;

export const mapJoinErrorMessage = (error: unknown): string => {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 404) {
      return 'No pudimos encontrar este workspace con el código proporcionado.';
    }

    return error.error?.message ?? error.message ?? 'No pudimos cargar la invitación.';
  }

  return 'No pudimos cargar la invitación.';
};
