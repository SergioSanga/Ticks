import { computed, inject } from '@angular/core';
import { Router } from '@angular/router';
import { patchState, signalStore, withComputed, withMethods, withState } from '@ngrx/signals';
import { firstValueFrom } from 'rxjs';
import { ROUTES } from '../../../core/constants';
import { WorkspaceInvite } from '../../../models';
import { WorkspaceService } from '../services/workspace.service';
import { buildInviteUrl, formatMemberCountLabel, mapJoinErrorMessage } from '../utils/join.utils';

export type CopyState = 'idle' | 'copied' | 'error';

export interface WorkspaceState {
  workspace: WorkspaceInvite | null;
  inviteCode: string | null;
  isLoading: boolean;
  isJoining: boolean;
  isJoined: boolean;
  error: string | null;
  copyState: CopyState;
}

export const initialWorkspaceState: WorkspaceState = {
  workspace: null,
  inviteCode: null,
  isLoading: true,
  isJoining: false,
  isJoined: false,
  error: null,
  copyState: 'idle',
};

export const WorkspaceStore = signalStore(
  { providedIn: 'root' },
  withState(initialWorkspaceState),
  withComputed(store => ({
    workspaceInitial: computed(() => {
      const name = store.workspace()?.name ?? '';
      return name.trim().charAt(0).toUpperCase() || 'W';
    }),
    inviteUrl: computed(() => buildInviteUrl(store.inviteCode())),
    memberCountLabel: computed(() => formatMemberCountLabel(store.workspace()?.memberCount)),
    canContinue: computed(() => store.isJoined()),
  })),
  withMethods((store, workspaceService = inject(WorkspaceService), router = inject(Router)) => {
    const setErrorState = (error: unknown): void => {
      patchState(store, {
        error: mapJoinErrorMessage(error),
        isLoading: false,
      });
    };

    const hydrateInvite = async (code: string | null): Promise<void> => {
      if (!code) {
        patchState(store, {
          ...initialWorkspaceState,
          isLoading: false,
          error: 'No se encontró un código de invitación válido.',
        });
        return;
      }

      patchState(store, {
        ...initialWorkspaceState,
        inviteCode: code,
        isLoading: true,
      });

      try {
        const workspace = await firstValueFrom(workspaceService.getWorkspaceByInviteCode(code));
        patchState(store, {
          workspace,
          isLoading: false,
          error: null,
        });
      } catch (error) {
        setErrorState(error);
      }
    };

    return {
      async loadInvite(code: string | null): Promise<void> {
        await hydrateInvite(code);
      },

      async retry(): Promise<void> {
        await hydrateInvite(store.inviteCode());
      },

      async copyInviteLink(): Promise<boolean> {
        const url = store.inviteUrl();
        if (!url || !navigator.clipboard?.writeText) {
          patchState(store, { copyState: 'error' });
          return false;
        }

        try {
          await navigator.clipboard.writeText(url);
          patchState(store, { copyState: 'copied' });
          window.setTimeout(() => patchState(store, { copyState: 'idle' }), 1500);
          return true;
        } catch {
          patchState(store, { copyState: 'error' });
          return false;
        }
      },

      async joinWorkspace(): Promise<boolean> {
        const code = store.inviteCode();
        if (!code || store.isJoining()) {
          return false;
        }

        patchState(store, { isJoining: true, error: null });

        try {
          await firstValueFrom(workspaceService.joinWorkspace(code));
          patchState(store, { isJoining: false, isJoined: true });
          return true;
        } catch (error) {
          patchState(store, { isJoining: false, error: mapJoinErrorMessage(error) });
          return false;
        }
      },

      async continueToChat(): Promise<void> {
        if (!store.isJoined()) {
          return;
        }

        await router.navigate([`/${ROUTES.WORKSPACE.ROOT}`, ROUTES.WORKSPACE.CHAT]);
      },

      clearError(): void {
        patchState(store, { error: null });
      },
    };
  })
);
