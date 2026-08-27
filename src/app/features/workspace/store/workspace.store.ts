import { computed, inject } from '@angular/core';
import { Router } from '@angular/router';
import { patchState, signalStore, withComputed, withMethods, withState } from '@ngrx/signals';
import { firstValueFrom } from 'rxjs';
import { ROUTES } from '../../../core/constants';
import { Workspace, WorkspaceInvite } from '../../../models';
import { WorkspaceService } from '../services/workspace.service';
import {
  buildInviteUrl,
  formatMemberCountLabel,
  isAlreadyMemberError,
  mapJoinErrorMessage,
} from '../utils/join.utils';

export type CopyState = 'idle' | 'copied' | 'error';

export interface WorkspaceState {
  workspaces: Workspace[];
  selectedWorkspace: Workspace | null;
  workspace: WorkspaceInvite | null;
  inviteCode: string | null;
  isLoading: boolean;
  isJoining: boolean;
  isJoined: boolean;
  isAlreadyMember: boolean;
  error: string | null;
  copyState: CopyState;
}

export const initialWorkspaceState: WorkspaceState = {
  workspaces: [],
  selectedWorkspace: null,
  workspace: null,
  inviteCode: null,
  isLoading: true,
  isJoining: false,
  isJoined: false,
  isAlreadyMember: false,
  error: null,
  copyState: 'idle',
};

const COPY_RESET_DELAY_MS = 1500;

const buildWorkspacePath = (...segments: string[]): string[] => [
  `/${ROUTES.WORKSPACE.ROOT}`,
  ...segments,
];

export const WorkspaceStore = signalStore(
  { providedIn: 'root' },
  withState(initialWorkspaceState),
  withComputed(store => ({
    hasWorkspaces: computed(() => store.workspaces().length > 0),
    workspaceInitial: computed(() => {
      const name = store.workspace()?.name ?? '';
      return name.trim().charAt(0).toUpperCase() || 'W';
    }),
    selectedWorkspaceInitial: computed(() => {
      const name = store.selectedWorkspace()?.name ?? '';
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
        const workspaces = await firstValueFrom(workspaceService.getWorkspaces());
        const selectedWorkspace = workspaces.find(item => item.inviteCode === code) ?? null;

        patchState(store, {
          workspace,
          workspaces,
          selectedWorkspace,
          isLoading: false,
          isJoined: Boolean(selectedWorkspace),
          error: null,
        });
      } catch (error) {
        setErrorState(error);
      }
    };

    const hydrateWorkspaces = async (): Promise<void> => {
      patchState(store, {
        ...initialWorkspaceState,
        isLoading: true,
      });

      try {
        const workspaces = await firstValueFrom(workspaceService.getWorkspaces());
        patchState(store, {
          workspaces,
          isLoading: false,
          error: null,
        });
      } catch (error) {
        setErrorState(error);
      }
    };

    const executeJoin = async (): Promise<boolean> => {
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
        if (isAlreadyMemberError(error)) {
          patchState(store, {
            isJoining: false,
            isJoined: true,
            isAlreadyMember: true,
            error: null,
          });
          return true;
        }

        patchState(store, { isJoining: false, error: mapJoinErrorMessage(error) });
        return false;
      }
    };

    return {
      async loadWorkspaces(): Promise<void> {
        await hydrateWorkspaces();
      },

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
          window.setTimeout(() => patchState(store, { copyState: 'idle' }), COPY_RESET_DELAY_MS);
          return true;
        } catch {
          patchState(store, { copyState: 'error' });
          return false;
        }
      },

      async joinWorkspace(): Promise<boolean> {
        return executeJoin();
      },

      async continueToChat(): Promise<void> {
        if (!store.isJoined()) return;
        await router.navigate(buildWorkspacePath(ROUTES.WORKSPACE.CHAT));
      },

      async selectWorkspace(workspace: Workspace): Promise<void> {
        patchState(store, { selectedWorkspace: workspace });
        await router.navigate(buildWorkspacePath(ROUTES.WORKSPACE.CHAT));
      },

      clearError(): void {
        patchState(store, { error: null });
      },
    };
  })
);
