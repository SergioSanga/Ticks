import { computed, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { Router } from '@angular/router';
import { patchState, signalStore, withComputed, withMethods, withState } from '@ngrx/signals';
import { firstValueFrom, Observable } from 'rxjs';
import { FULL_ROUTES, ROUTES, STORAGE_KEYS } from '../../../core/constants';
import { UpdateWorkspaceRequest, Workspace, WorkspaceInvite } from '../../../models';
import { StorageUtils } from '../../../utils/storage.utils';
import { WorkspaceMemberDto, WorkspaceService } from '../services/workspace.service';
import { WorkspaceFilter } from '../models/workspace-filter.model';
import {
  buildInviteUrl,
  formatMemberCountLabel,
  isAlreadyMemberError,
  mapWorkspaceErrorMessage,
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
  joinError: string | null;
  copyState: CopyState;
  searchQuery: string;
  filter: WorkspaceFilter;
  members: WorkspaceMemberDto[];
  membersLoading: boolean;
  membersError: string | null;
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
  joinError: null,
  copyState: 'idle',
  searchQuery: '',
  filter: 'all',
  members: [],
  membersLoading: false,
  membersError: null,
};

const MEMBERS_LOAD_ERROR = 'No se pudieron cargar los miembros.';
const MEMBERS_REMOVE_ERROR = 'No se pudo eliminar al miembro.';

const mapRemoveMemberError = (error: unknown): string => {
  if (error instanceof HttpErrorResponse) {
    return error.error?.message ?? MEMBERS_REMOVE_ERROR;
  }
  return MEMBERS_REMOVE_ERROR;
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
    let loadVersion = 0;
    const persistSelection = (workspace: Workspace | null): void => {
      if (workspace) StorageUtils.set(STORAGE_KEYS.SELECTED_WORKSPACE_ID, workspace.id);
      else StorageUtils.remove(STORAGE_KEYS.SELECTED_WORKSPACE_ID);
    };
    const chooseWorkspace = (workspaces: Workspace[]): Workspace | null => {
      const preferredId =
        store.selectedWorkspace()?.id ??
        StorageUtils.get<string>(STORAGE_KEYS.SELECTED_WORKSPACE_ID);
      return workspaces.find(workspace => workspace.id === preferredId) ?? workspaces[0] ?? null;
    };
    const setErrorState = (error: unknown): void => {
      patchState(store, {
        error: mapWorkspaceErrorMessage(error),
        isLoading: false,
      });
    };

    const mutateWorkspace = async <T>(
      operation: Observable<T>,
      onSuccess: (result: T) => Partial<WorkspaceState>
    ): Promise<boolean> => {
      try {
        const result = await firstValueFrom(operation);
        loadVersion++;
        patchState(store, { ...onSuccess(result), error: null, isLoading: false });
        persistSelection(store.selectedWorkspace());
        return true;
      } catch (error) {
        patchState(store, { error: mapWorkspaceErrorMessage(error) });
        return false;
      }
    };

    const fetchInviteData = async (code: string): Promise<WorkspaceInvite> => {
      return firstValueFrom(workspaceService.getWorkspaceByInviteCode(code));
    };

    const fetchWorkspaces = async (): Promise<Workspace[]> => {
      return firstValueFrom(workspaceService.getWorkspaces());
    };

    const hydrateInvite = async (code: string | null): Promise<void> => {
      if (!code) {
        patchState(store, {
          ...initialWorkspaceState,
          workspaces: store.workspaces(),
          selectedWorkspace: store.selectedWorkspace(),
          isLoading: false,
          error: 'No se encontró un código de invitación válido.',
        });
        return;
      }

      patchState(store, {
        ...initialWorkspaceState,
        workspaces: store.workspaces(),
        selectedWorkspace: store.selectedWorkspace(),
        inviteCode: code,
        isLoading: true,
      });

      try {
        const workspace = await fetchInviteData(code);
        const workspaces = await fetchWorkspaces();
        const invitedWorkspace = workspaces.find(item => item.id === workspace.id);
        const selectedWorkspace = invitedWorkspace ?? chooseWorkspace(workspaces);
        persistSelection(selectedWorkspace);

        patchState(store, {
          workspace,
          workspaces,
          selectedWorkspace,
          isLoading: false,
          isJoined: Boolean(invitedWorkspace),
          isAlreadyMember: Boolean(invitedWorkspace),
          error: null,
          joinError: null,
        });
      } catch (error) {
        setErrorState(error);
      }
    };

    const hydrateWorkspaces = async (): Promise<void> => {
      const version = ++loadVersion;
      patchState(store, { isLoading: true, error: null });

      try {
        const workspaces = await fetchWorkspaces();
        if (version !== loadVersion) return;
        const selected = chooseWorkspace(workspaces);
        persistSelection(selected);
        patchState(store, {
          workspaces,
          selectedWorkspace: selected,
          isLoading: false,
          error: null,
        });
      } catch (error) {
        if (version !== loadVersion) return;
        setErrorState(error);
      }
    };

    const executeJoin = async (): Promise<boolean> => {
      const code = store.inviteCode();
      if (!code || store.isJoining()) {
        return false;
      }

      patchState(store, { isJoining: true, error: null, joinError: null });

      try {
        const joined = await firstValueFrom(workspaceService.joinWorkspace(code));
        loadVersion++;
        persistSelection(joined);
        patchState(store, {
          workspaces: [...store.workspaces().filter(item => item.id !== joined.id), joined],
          selectedWorkspace: joined,
          isJoining: false,
          isJoined: true,
          isLoading: false,
        });
        return true;
      } catch (error) {
        if (isAlreadyMemberError(error)) {
          await hydrateWorkspaces();
          const invited = store.workspaces().find(item => item.id === store.workspace()?.id);
          if (invited) {
            patchState(store, { selectedWorkspace: invited });
            persistSelection(invited);
          }
          patchState(store, {
            isJoining: false,
            isJoined: true,
            isAlreadyMember: true,
            error: null,
          });
          return true;
        }

        patchState(store, { isJoining: false, joinError: mapWorkspaceErrorMessage(error) });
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

      setSearchQuery(query: string): void {
        patchState(store, { searchQuery: query });
      },

      setFilter(filter: WorkspaceFilter): void {
        patchState(store, { filter });
      },

      async createWorkspace(name: string): Promise<boolean> {
        return mutateWorkspace(workspaceService.createWorkspace({ name }), created => ({
          workspaces: [...store.workspaces(), created],
          selectedWorkspace: created,
        }));
      },

      async updateWorkspace(id: string, request: UpdateWorkspaceRequest): Promise<boolean> {
        return mutateWorkspace(workspaceService.updateWorkspace(id, request), updated => ({
          workspaces: store.workspaces().map(w => (w.id === id ? updated : w)),
          selectedWorkspace:
            store.selectedWorkspace()?.id === id ? updated : store.selectedWorkspace(),
        }));
      },

      async deleteWorkspace(id: string): Promise<boolean> {
        return mutateWorkspace(workspaceService.deleteWorkspace(id), () => {
          const workspaces = store.workspaces().filter(w => w.id !== id);
          return {
            workspaces,
            selectedWorkspace: chooseWorkspace(workspaces),
          };
        });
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
        const joined = await executeJoin();
        if (joined) {
          await router.navigate([FULL_ROUTES.MESSAGES]);
        }
        return joined;
      },

      async continueToChat(): Promise<void> {
        if (!store.isJoined()) return;
        await router.navigate([FULL_ROUTES.MESSAGES]);
      },

      async selectWorkspace(workspace: Workspace): Promise<void> {
        patchState(store, { selectedWorkspace: workspace });
        StorageUtils.set(STORAGE_KEYS.SELECTED_WORKSPACE_ID, workspace.id);
        await router.navigate(buildWorkspacePath(ROUTES.WORKSPACE.LIST));
      },

      setSelectedWorkspace(workspace: Workspace): void {
        patchState(store, { selectedWorkspace: workspace });
        StorageUtils.set(STORAGE_KEYS.SELECTED_WORKSPACE_ID, workspace.id);
      },

      async loadMembers(workspaceId: string): Promise<void> {
        patchState(store, { members: [], membersLoading: true, membersError: null });

        try {
          const members = await firstValueFrom(workspaceService.getWorkspaceMembers(workspaceId));
          patchState(store, { members, membersLoading: false });
        } catch {
          patchState(store, { membersLoading: false, membersError: MEMBERS_LOAD_ERROR });
        }
      },

      async removeMember(workspaceId: string, targetUserId: string): Promise<boolean> {
        try {
          await firstValueFrom(workspaceService.removeWorkspaceMember(workspaceId, targetUserId));
        } catch (error) {
          patchState(store, { membersError: mapRemoveMemberError(error) });
          return false;
        }

        const members = store.members().filter(member => member.userId !== targetUserId);
        const memberCount = members.length;
        const selectedWorkspace = store.selectedWorkspace();
        patchState(store, {
          members,
          membersError: null,
          workspaces: store
            .workspaces()
            .map(workspace =>
              workspace.id === workspaceId ? { ...workspace, memberCount } : workspace
            ),
          selectedWorkspace:
            selectedWorkspace?.id === workspaceId
              ? { ...selectedWorkspace, memberCount }
              : selectedWorkspace,
        });
        return true;
      },

      clearMembers(): void {
        patchState(store, { members: [], membersLoading: false, membersError: null });
      },

      clearError(): void {
        patchState(store, { error: null });
      },
    };
  })
);
