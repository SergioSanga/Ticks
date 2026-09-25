import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { of, Subject, throwError } from 'rxjs';
import { Workspace } from '../../../models';
import { WorkspaceMemberDto, WorkspaceService } from '../services/workspace.service';
import { StorageUtils } from '../../../utils/storage.utils';
import { STORAGE_KEYS } from '../../../core/constants';
import { WorkspaceStore } from './workspace.store';

jest.mock('../../../utils/storage.utils', () => ({
  StorageUtils: {
    set: jest.fn(),
    get: jest.fn(),
    remove: jest.fn(),
  },
}));

describe('WorkspaceStore', () => {
  let store: InstanceType<typeof WorkspaceStore>;
  let workspaceService: WorkspaceService;
  let router: Router;

  beforeEach(() => {
    jest.clearAllMocks();
    (StorageUtils.get as jest.Mock).mockReturnValue(null);
    TestBed.configureTestingModule({
      providers: [
        {
          provide: WorkspaceService,
          useValue: {
            getWorkspaces: jest.fn(),
            getWorkspaceByInviteCode: jest.fn(),
            joinWorkspace: jest.fn(),
            deleteWorkspace: jest.fn(),
            createWorkspace: jest.fn(),
            updateWorkspace: jest.fn(),
            getWorkspaceMembers: jest.fn(),
            removeWorkspaceMember: jest.fn(),
          },
        },
        {
          provide: Router,
          useValue: {
            navigate: jest.fn().mockResolvedValue(true),
          },
        },
      ],
    });

    store = TestBed.inject(WorkspaceStore);
    workspaceService = TestBed.inject(WorkspaceService);
    router = TestBed.inject(Router);
  });

  const workspace = (id: string): Workspace => ({
    id,
    name: id,
    ownerId: 'user-1',
    createdAt: new Date(),
    updatedAt: new Date(),
  });

  it.each([null, 'removed-workspace'])(
    'selects and persists a fallback for saved ID %s',
    async savedId => {
      (StorageUtils.get as jest.Mock).mockReturnValue(savedId);
      jest
        .spyOn(workspaceService, 'getWorkspaces')
        .mockReturnValue(of([workspace('first'), workspace('second')]));
      await store.loadWorkspaces();
      expect(store.selectedWorkspace()?.id).toBe('first');
      expect(StorageUtils.set).toHaveBeenCalledWith(STORAGE_KEYS.SELECTED_WORKSPACE_ID, 'first');
    }
  );

  it('preserves a selection made while loading and ignores an older response', async () => {
    const first = new Subject<Workspace[]>();
    const second = new Subject<Workspace[]>();
    jest
      .spyOn(workspaceService, 'getWorkspaces')
      .mockReturnValueOnce(first)
      .mockReturnValueOnce(second);
    const pendingFirst = store.loadWorkspaces();
    const pendingSecond = store.loadWorkspaces();
    store.setSelectedWorkspace(workspace('second'));
    second.next([workspace('first'), workspace('second')]);
    await pendingSecond;
    first.next([workspace('obsolete')]);
    await pendingFirst;
    expect(store.selectedWorkspace()?.id).toBe('second');
    expect(store.workspaces().map(item => item.id)).toEqual(['first', 'second']);
  });

  it('selects a remaining workspace after deletion', async () => {
    jest
      .spyOn(workspaceService, 'getWorkspaces')
      .mockReturnValue(of([workspace('first'), workspace('second')]));
    jest.spyOn(workspaceService, 'deleteWorkspace').mockReturnValue(of(void 0));
    await store.loadWorkspaces();
    await store.deleteWorkspace('first');
    expect(store.selectedWorkspace()?.id).toBe('second');
    expect(StorageUtils.set).toHaveBeenLastCalledWith(STORAGE_KEYS.SELECTED_WORKSPACE_ID, 'second');
  });

  it('selects newly created workspaces and refreshes their selected name on rename', async () => {
    const created = workspace('created');
    jest.spyOn(workspaceService, 'createWorkspace').mockReturnValue(of(created));
    jest
      .spyOn(workspaceService, 'updateWorkspace')
      .mockReturnValue(of({ ...created, name: 'Renamed' }));
    expect(await store.createWorkspace(created.name)).toBe(true);
    expect(store.selectedWorkspace()).toEqual(created);
    await store.updateWorkspace(created.id, { name: 'Renamed' });
    expect(store.selectedWorkspace()?.name).toBe('Renamed');
  });

  it('clears invalid selection for an empty list but preserves it on temporary failure', async () => {
    store.setSelectedWorkspace(workspace('first'));
    jest
      .spyOn(workspaceService, 'getWorkspaces')
      .mockReturnValue(throwError(() => new Error('offline')));
    await store.loadWorkspaces();
    expect(store.selectedWorkspace()?.id).toBe('first');
    jest.spyOn(workspaceService, 'getWorkspaces').mockReturnValue(of([]));
    await store.loadWorkspaces();
    expect(store.selectedWorkspace()).toBeNull();
    expect(StorageUtils.remove).toHaveBeenCalledWith(STORAGE_KEYS.SELECTED_WORKSPACE_ID);
  });

  it('loads the authenticated workspaces', async () => {
    jest.spyOn(workspaceService, 'getWorkspaces').mockReturnValue(
      of([
        {
          id: 'workspace-1',
          name: 'Acme',
          slug: 'acme',
          ownerId: 'user-1',
          createdAt: new Date(),
          updatedAt: new Date(),
        },
      ])
    );

    await store.loadWorkspaces();

    expect(workspaceService.getWorkspaces).toHaveBeenCalled();
    expect(store.workspaces()).toHaveLength(1);
    expect(store.error()).toBeNull();
    expect(store.isLoading()).toBe(false);
  });

  it('handles an empty workspace list', async () => {
    jest.spyOn(workspaceService, 'getWorkspaces').mockReturnValue(of([]));

    await store.loadWorkspaces();

    expect(store.workspaces()).toEqual([]);
    expect(store.hasWorkspaces()).toBe(false);
  });

  it('navigates to list after a workspace is selected', async () => {
    const navigateSpy = jest.spyOn(router, 'navigate');

    await store.selectWorkspace({
      id: 'workspace-1',
      name: 'Acme',
      slug: 'acme',
      ownerId: 'user-1',
      createdAt: new Date(),
      updatedAt: new Date(),
    });

    expect(store.selectedWorkspace()?.id).toBe('workspace-1');
    expect(navigateSpy).toHaveBeenCalledWith(['/workspace', 'list']);
  });

  it('loads invite data for a valid code', async () => {
    jest.spyOn(workspaceService, 'getWorkspaceByInviteCode').mockReturnValue(
      of({
        id: 'workspace-1',
        name: 'Acme',
        icon: null,
        memberCount: 12,
      })
    );
    jest.spyOn(workspaceService, 'getWorkspaces').mockReturnValue(of([]));

    await store.loadInvite('acme-invite');

    expect(workspaceService.getWorkspaceByInviteCode).toHaveBeenCalledWith('acme-invite');
    expect(store.workspace()?.name).toBe('Acme');
    expect(store.isLoading()).toBe(false);
    expect(store.error()).toBeNull();
  });

  it('handles a missing invite code', async () => {
    await store.loadInvite(null);

    expect(store.error()).toBe('No se encontró un código de invitación válido.');
    expect(store.isLoading()).toBe(false);
    expect(store.workspace()).toBeNull();
  });

  it('joins successfully and flips the joined state', async () => {
    jest.spyOn(workspaceService, 'getWorkspaceByInviteCode').mockReturnValue(
      of({
        id: 'workspace-1',
        name: 'Acme',
        icon: null,
        memberCount: 12,
      })
    );
    jest.spyOn(workspaceService, 'getWorkspaces').mockReturnValue(of([]));
    jest.spyOn(workspaceService, 'joinWorkspace').mockReturnValue(
      of({
        id: 'workspace-1',
        name: 'Acme',
      })
    );

    await store.loadInvite('acme-invite');
    const joined = await store.joinWorkspace();

    expect(joined).toBe(true);
    expect(store.isJoined()).toBe(true);
    expect(store.isJoining()).toBe(false);
  });

  it('blocks continue until join succeeds', async () => {
    const navigateSpy = jest.spyOn(router, 'navigate');

    await store.continueToChat();
    expect(navigateSpy).not.toHaveBeenCalled();

    jest.spyOn(workspaceService, 'getWorkspaceByInviteCode').mockReturnValue(
      of({
        id: 'workspace-1',
        name: 'Acme',
        icon: null,
        memberCount: 12,
      })
    );
    jest.spyOn(workspaceService, 'getWorkspaces').mockReturnValue(of([]));
    jest.spyOn(workspaceService, 'joinWorkspace').mockReturnValue(
      of({
        id: 'workspace-1',
        name: 'Acme',
      })
    );

    await store.loadInvite('acme-invite');
    await store.joinWorkspace();
    await store.continueToChat();

    expect(navigateSpy).toHaveBeenCalledWith(['/messages']);
  });

  it('copies the invite url successfully', async () => {
    Object.defineProperty(navigator, 'clipboard', {
      configurable: true,
      value: {
        writeText: jest.fn().mockResolvedValue(undefined),
      },
    });

    jest.spyOn(workspaceService, 'getWorkspaceByInviteCode').mockReturnValue(
      of({
        id: 'workspace-1',
        name: 'Acme',
        icon: null,
        memberCount: 12,
      })
    );
    jest.spyOn(workspaceService, 'getWorkspaces').mockReturnValue(of([]));

    await store.loadInvite('acme-invite');
    const copied = await store.copyInviteLink();

    expect(copied).toBe(true);
    expect(navigator.clipboard.writeText).toHaveBeenCalledWith(
      'http://localhost/workspace/join/acme-invite'
    );
    expect(store.copyState()).toBe('copied');
  });

  it('maps http errors consistently', async () => {
    jest
      .spyOn(workspaceService, 'getWorkspaceByInviteCode')
      .mockReturnValue(
        throwError(() => new HttpErrorResponse({ status: 404, statusText: 'Not Found' }))
      );

    await store.loadInvite('acme-invite');

    expect(store.error()).toBe('No pudimos encontrar este workspace con el código proporcionado.');
  });

  it('keeps localized backend join errors in joinError', async () => {
    jest.spyOn(workspaceService, 'getWorkspaceByInviteCode').mockReturnValue(
      of({
        id: 'workspace-1',
        name: 'Acme',
        icon: null,
        memberCount: 12,
      })
    );
    jest.spyOn(workspaceService, 'getWorkspaces').mockReturnValue(of([]));
    jest.spyOn(workspaceService, 'joinWorkspace').mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 400,
            statusText: 'Bad Request',
            error: { message: 'No puedes unirte a este workspace' },
          })
      )
    );

    await store.loadInvite('acme-invite');
    const joined = await store.joinWorkspace();

    expect(joined).toBe(false);
    expect(store.joinError()).toBe('No puedes unirte a este workspace');
    expect(store.error()).toBeNull();
    expect(store.isJoined()).toBe(false);
  });

  it('clears joinError when a later join succeeds', async () => {
    jest.spyOn(workspaceService, 'getWorkspaceByInviteCode').mockReturnValue(
      of({
        id: 'workspace-1',
        name: 'Acme',
        icon: null,
        memberCount: 12,
      })
    );
    jest.spyOn(workspaceService, 'getWorkspaces').mockReturnValue(of([]));
    const joinSpy = jest
      .spyOn(workspaceService, 'joinWorkspace')
      .mockReturnValueOnce(
        throwError(
          () =>
            new HttpErrorResponse({
              status: 500,
              statusText: 'Internal Server Error',
              error: { message: 'Fallo temporal' },
            })
        )
      )
      .mockReturnValueOnce(of(workspace('workspace-1')));

    await store.loadInvite('acme-invite');
    await store.joinWorkspace();
    expect(store.joinError()).toBe('Fallo temporal');

    const joined = await store.joinWorkspace();

    expect(joinSpy).toHaveBeenCalledTimes(2);
    expect(joined).toBe(true);
    expect(store.joinError()).toBeNull();
    expect(store.isJoined()).toBe(true);
  });

  it('sets isAlreadyMember when backend returns 409', async () => {
    jest.spyOn(workspaceService, 'getWorkspaceByInviteCode').mockReturnValue(
      of({
        id: 'workspace-1',
        name: 'Acme',
        icon: null,
        memberCount: 12,
      })
    );
    jest.spyOn(workspaceService, 'getWorkspaces').mockReturnValue(of([]));
    jest.spyOn(workspaceService, 'joinWorkspace').mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 409,
            statusText: 'Conflict',
            error: { message: 'Already a member' },
          })
      )
    );

    await store.loadInvite('acme-invite');
    const joined = await store.joinWorkspace();

    expect(joined).toBe(true);
    expect(store.isAlreadyMember()).toBe(true);
    expect(store.isJoined()).toBe(true);
    expect(store.error()).toBeNull();
  });

  it('marks the workspace as already joined when it appears in the authenticated workspace list', async () => {
    jest.spyOn(workspaceService, 'getWorkspaceByInviteCode').mockReturnValue(
      of({
        id: 'workspace-1',
        name: 'Acme',
        icon: null,
        memberCount: 12,
      })
    );
    jest.spyOn(workspaceService, 'getWorkspaces').mockReturnValue(
      of([
        {
          id: 'workspace-1',
          name: 'Acme',
          inviteCode: 'acme-invite',
          ownerId: 'user-1',
          createdAt: new Date(),
          updatedAt: new Date(),
        },
      ])
    );

    await store.loadInvite('acme-invite');

    expect(store.isJoined()).toBe(true);
    expect(store.isAlreadyMember()).toBe(true);
    expect(store.canContinue()).toBe(true);
    expect(store.selectedWorkspace()?.inviteCode).toBe('acme-invite');
  });

  it('persists selected workspace ID to localStorage on selectWorkspace', async () => {
    jest.spyOn(workspaceService, 'getWorkspaces').mockReturnValue(
      of([
        {
          id: 'workspace-1',
          name: 'Acme',
          slug: 'acme',
          ownerId: 'user-1',
          createdAt: new Date(),
          updatedAt: new Date(),
        },
      ])
    );

    await store.loadWorkspaces();
    await store.selectWorkspace({
      id: 'workspace-1',
      name: 'Acme',
      slug: 'acme',
      ownerId: 'user-1',
      createdAt: new Date(),
      updatedAt: new Date(),
    });

    expect(StorageUtils.set).toHaveBeenCalledWith(
      STORAGE_KEYS.SELECTED_WORKSPACE_ID,
      'workspace-1'
    );
  });

  it('restores selected workspace from localStorage on loadWorkspaces', async () => {
    jest.spyOn(workspaceService, 'getWorkspaces').mockReturnValue(
      of([
        {
          id: 'workspace-1',
          name: 'Acme',
          slug: 'acme',
          ownerId: 'user-1',
          createdAt: new Date(),
          updatedAt: new Date(),
        },
      ])
    );
    (StorageUtils.get as jest.Mock).mockReturnValue('workspace-1');

    await store.loadWorkspaces();

    expect(store.selectedWorkspace()?.id).toBe('workspace-1');
    expect(StorageUtils.get).toHaveBeenCalledWith(STORAGE_KEYS.SELECTED_WORKSPACE_ID);
  });

  it('clears localStorage when deleting the selected workspace', async () => {
    jest.spyOn(workspaceService, 'getWorkspaces').mockReturnValue(
      of([
        {
          id: 'workspace-1',
          name: 'Acme',
          slug: 'acme',
          ownerId: 'user-1',
          createdAt: new Date(),
          updatedAt: new Date(),
        },
      ])
    );
    (StorageUtils.get as jest.Mock).mockReturnValue('workspace-1');
    await store.loadWorkspaces();

    jest.spyOn(workspaceService, 'deleteWorkspace').mockReturnValue(of(void 0));
    await store.deleteWorkspace('workspace-1');

    expect(StorageUtils.remove).toHaveBeenCalledWith(STORAGE_KEYS.SELECTED_WORKSPACE_ID);
    expect(store.selectedWorkspace()).toBeNull();
  });

  describe('workspace members', () => {
    const member = (userId: string, roleName = 'MEMBER'): WorkspaceMemberDto => ({
      id: `m-${userId}`,
      userId,
      username: userId,
      name: `User ${userId}`,
      roleName,
      createdAt: '2024-01-01T00:00:00',
      isActive: true,
    });

    it('loads workspace members', async () => {
      jest
        .spyOn(workspaceService, 'getWorkspaceMembers')
        .mockReturnValue(of([member('u-1'), member('u-2', 'ADMIN')]));

      await store.loadMembers('ws-1');

      expect(workspaceService.getWorkspaceMembers).toHaveBeenCalledWith('ws-1');
      expect(store.members()).toHaveLength(2);
      expect(store.membersLoading()).toBe(false);
      expect(store.membersError()).toBeNull();
    });

    it('handles a members load failure', async () => {
      jest
        .spyOn(workspaceService, 'getWorkspaceMembers')
        .mockReturnValue(throwError(() => new Error('offline')));

      await store.loadMembers('ws-1');

      expect(store.members()).toEqual([]);
      expect(store.membersLoading()).toBe(false);
      expect(store.membersError()).toBe('No se pudieron cargar los miembros.');
    });

    it('removes a member and syncs memberCount', async () => {
      const shared = { ...workspace('ws-1'), memberCount: 2 };
      jest.spyOn(workspaceService, 'getWorkspaces').mockReturnValue(of([shared]));
      jest
        .spyOn(workspaceService, 'getWorkspaceMembers')
        .mockReturnValue(of([member('u-1'), member('u-2')]));
      jest.spyOn(workspaceService, 'removeWorkspaceMember').mockReturnValue(of(void 0));
      await store.loadWorkspaces();
      await store.loadMembers('ws-1');

      const removed = await store.removeMember('ws-1', 'u-2');

      expect(removed).toBe(true);
      expect(workspaceService.removeWorkspaceMember).toHaveBeenCalledWith('ws-1', 'u-2');
      expect(store.members().map(item => item.userId)).toEqual(['u-1']);
      expect(store.workspaces()[0].memberCount).toBe(1);
      expect(store.selectedWorkspace()?.memberCount).toBe(1);
      expect(store.membersError()).toBeNull();
    });

    it('reports an error when removal fails', async () => {
      jest.spyOn(workspaceService, 'removeWorkspaceMember').mockReturnValue(
        throwError(
          () =>
            new HttpErrorResponse({
              status: 403,
              error: { message: 'error.workspace.insufficient_role' },
            })
        )
      );

      const removed = await store.removeMember('ws-1', 'u-2');

      expect(removed).toBe(false);
      expect(store.membersError()).toBe('error.workspace.insufficient_role');
    });

    it('clears members state', async () => {
      jest.spyOn(workspaceService, 'getWorkspaceMembers').mockReturnValue(of([member('u-1')]));
      await store.loadMembers('ws-1');

      store.clearMembers();

      expect(store.members()).toEqual([]);
      expect(store.membersLoading()).toBe(false);
      expect(store.membersError()).toBeNull();
    });
  });
});
