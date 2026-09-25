import { TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { provideHttpClient } from '@angular/common/http';
import { HttpErrorResponse } from '@angular/common/http';
import { provideRouter } from '@angular/router';
import { signal } from '@angular/core';
import { of, throwError } from 'rxjs';
import { WorkspaceListComponent } from './workspace-list.component';
import { WorkspaceMemberDto, WorkspaceService } from '../../services/workspace.service';
import { WorkspaceDetailsPanelComponent } from '../../components/workspace-details-panel/workspace-details-panel.component';
import { AuthStore } from '../../../auth/store/auth.store';
import { NotificationsStore } from '../../../notifications/store/notifications.store';
import { PresenceService } from '../../../../core/services/presence.service';
import { I18nService } from '../../../../core/services/i18n.service';

const mockWorkspace = {
  id: 'ws-1',
  name: 'Acme',
  ownerId: 'u-1',
  inviteCode: 'abc123',
  memberCount: 2,
  createdAt: new Date('2024-01-12T00:00:00'),
  updatedAt: new Date('2024-06-15T00:00:00'),
};

const mockMember: WorkspaceMemberDto = {
  id: 'm-u-2',
  userId: 'u-2',
  username: 'carlosm',
  name: 'Carlos Moreno',
  roleName: 'MEMBER',
  createdAt: '2024-01-12T00:00:00',
  isActive: true,
};

describe('WorkspaceListComponent', () => {
  let workspaceService: {
    getWorkspaces: jest.Mock;
    getWorkspaceMembers: jest.Mock;
    removeWorkspaceMember: jest.Mock;
    createWorkspace: jest.Mock;
    updateWorkspace: jest.Mock;
    deleteWorkspace: jest.Mock;
    getWorkspaceByInviteCode: jest.Mock;
    joinWorkspace: jest.Mock;
  };

  beforeEach(async () => {
    workspaceService = {
      getWorkspaces: jest.fn(() => of([mockWorkspace])),
      getWorkspaceMembers: jest.fn(() => of([mockMember])),
      removeWorkspaceMember: jest.fn(() => of(void 0)),
      createWorkspace: jest.fn(),
      updateWorkspace: jest.fn(),
      deleteWorkspace: jest.fn(),
      getWorkspaceByInviteCode: jest.fn(),
      joinWorkspace: jest.fn(),
    };

    await TestBed.configureTestingModule({
      imports: [WorkspaceListComponent],
      providers: [
        provideHttpClient(),
        provideRouter([]),
        { provide: WorkspaceService, useValue: workspaceService },
        {
          provide: AuthStore,
          useValue: { user: jest.fn(() => ({ id: 'u-1', name: 'Ana García' })) },
        },
        {
          provide: NotificationsStore,
          useValue: {
            unreadCount: signal<number | null>(0),
            latestItems: signal([]),
            isLoadingRecent: signal(false),
            loadUnreadCount: jest.fn(),
            refreshRecent: jest.fn(),
            markAsRead: jest.fn(),
            markAllRead: jest.fn(),
          },
        },
        { provide: PresenceService, useValue: { currentStatus: signal('online') } },
        { provide: I18nService, useValue: { translate: (key: string) => key } },
      ],
    }).compileComponents();
  });

  async function create(): Promise<
    ReturnType<typeof TestBed.createComponent<WorkspaceListComponent>>
  > {
    const fixture = TestBed.createComponent(WorkspaceListComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    return fixture;
  }

  async function openDetails(
    fixture: ReturnType<typeof TestBed.createComponent<WorkspaceListComponent>>
  ): Promise<void> {
    fixture.componentInstance.onViewDetails(mockWorkspace);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    const panel = fixture.debugElement.query(By.directive(WorkspaceDetailsPanelComponent))
      ?.componentInstance as WorkspaceDetailsPanelComponent;
    panel.setTab('members');
    fixture.detectChanges();
  }

  it('should create', async () => {
    expect((await create()).componentInstance).toBeTruthy();
  });

  it('should show the Detalles action and no Cambiar button', async () => {
    const fixture = await create();
    const labels = Array.from(fixture.nativeElement.querySelectorAll('.ws-list__action-btn')).map(
      (btn: Element) => btn.textContent?.trim()
    );

    expect(labels).toContain('Detalles');
    expect(labels).not.toContain('Cambiar');
  });

  it('should open the details panel and load members on Detalles', async () => {
    const fixture = await create();

    await openDetails(fixture);

    expect(fixture.componentInstance.detailsWorkspace()?.id).toBe('ws-1');
    expect(workspaceService.getWorkspaceMembers).toHaveBeenCalledWith('ws-1');
    expect(fixture.nativeElement.querySelector('.ws-panel')).not.toBeNull();
  });

  it('should close the panel and clear members', async () => {
    const fixture = await create();
    await openDetails(fixture);

    fixture.componentInstance.onCloseDetails();
    fixture.detectChanges();

    expect(fixture.componentInstance.detailsWorkspace()).toBeNull();
    expect(fixture.nativeElement.querySelector('.ws-panel')).toBeNull();
  });

  it('should toast success when a member is removed', async () => {
    const fixture = await create();
    await openDetails(fixture);

    await fixture.componentInstance.onRemoveMember(mockMember);
    fixture.detectChanges();

    expect(workspaceService.removeWorkspaceMember).toHaveBeenCalledWith('ws-1', 'u-2');
    expect(fixture.componentInstance.toastVisible()).toBe(true);
    expect(fixture.componentInstance.toastMessage()).toBe('Miembro eliminado');
    expect(fixture.nativeElement.querySelector('.ws-panel__member-item')).toBeNull();
    expect(fixture.nativeElement.querySelector('.ws-panel__members-empty')).not.toBeNull();
  });

  it('should toast the backend message when removal fails', async () => {
    workspaceService.removeWorkspaceMember.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 403,
            error: { message: 'error.workspace.insufficient_role' },
          })
      )
    );
    const fixture = await create();
    await openDetails(fixture);

    await fixture.componentInstance.onRemoveMember(mockMember);
    fixture.detectChanges();

    expect(fixture.componentInstance.toastVisible()).toBe(true);
    expect(fixture.componentInstance.toastMessage()).toBe('error.workspace.insufficient_role');
    expect(fixture.nativeElement.querySelector('.ws-panel__member-item')).not.toBeNull();
  });
});
