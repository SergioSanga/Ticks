import { HttpErrorResponse } from '@angular/common/http';

export const buildInviteUrl = (code: string | null): string =>
  code ? `${window.location.origin}/workspace/join/${encodeURIComponent(code)}` : '';

export const formatMemberCountLabel = (count: number | null | undefined): string =>
  count === 1 ? '1 miembro' : `${count ?? 0} miembros`;

const ALREADY_MEMBER_SIGNALS = ['already', 'miembro'] as const;

export const isAlreadyMemberError = (error: unknown): boolean => {
  if (!(error instanceof HttpErrorResponse) || error.status !== 409) {
    return false;
  }
  const message = (error.error?.message ?? error.message ?? '').toLowerCase();
  return ALREADY_MEMBER_SIGNALS.some(signal => message.includes(signal));
};

export const mapWorkspaceErrorMessage = (error: unknown): string => {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 404) {
      return (
        error.error?.message ?? 'No pudimos encontrar este workspace con el código proporcionado.'
      );
    }

    return error.error?.message ?? error.message ?? 'Ocurrió un error inesperado.';
  }

  return 'Ocurrió un error inesperado.';
};
