import { TestBed } from '@angular/core/testing';
import { Workspace } from '../../../../models';
import { WorkspaceMemberDto } from '../../services/workspace.service';
import { WorkspaceDetailsPanelComponent } from './workspace-details-panel.component';

const mockWorkspace: Workspace = {
  id: 'ws-1',
  name: 'Acme',
  ownerId: 'u-1',
  inviteCode: 'abc123',
  memberCount: 3,
  createdAt: new Date('2024-01-12T00:00:00'),
  updatedAt: new Date('2024-06-15T00:00:00'),
};

const member = (userId: string, name: string, roleName: string): WorkspaceMemberDto => ({
  id: `m-${userId}`,
  userId,
  username: userId,
  name,
  roleName,
  createdAt: '2024-01-12T00:00:00',
  isActive: true,
});

const mockMembers: WorkspaceMemberDto[] = [
  member('u-1', 'Ana García', 'OWNER'),
  member('u-2', 'Carlos Moreno', 'ADMIN'),
  member('u-3', 'Lucía Vega', 'MEMBER'),
];

describe('WorkspaceDetailsPanelComponent', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WorkspaceDetailsPanelComponent],
    }).compileComponents();
  });

  function create(): ReturnType<typeof TestBed.createComponent<WorkspaceDetailsPanelComponent>> {
    return TestBed.createComponent(WorkspaceDetailsPanelComponent);
  }

  function openPanel(
    overrides: { currentUserId?: string; members?: WorkspaceMemberDto[] } = {}
  ): ReturnType<typeof TestBed.createComponent<WorkspaceDetailsPanelComponent>> {
    const fixture = create();
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('workspace', mockWorkspace);
    fixture.componentRef.setInput('members', overrides.members ?? mockMembers);
    fixture.componentRef.setInput('currentUserId', overrides.currentUserId ?? 'u-1');
    fixture.detectChanges();
    fixture.componentInstance.setTab('members');
    fixture.detectChanges();
    return fixture;
  }

  it('should create', () => {
    const fixture = create();
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('should not render panel when closed', () => {
    const fixture = create();
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('.ws-panel')).toBeNull();
  });

  it('should render workspace name when open', () => {
    const fixture = create();
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('workspace', mockWorkspace);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('.ws-panel__name')?.textContent?.trim()).toBe(
      'Acme'
    );
  });

  it('should emit closed when close button is clicked', () => {
    const fixture = create();
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('workspace', mockWorkspace);
    fixture.detectChanges();

    const spy = jest.fn();
    fixture.componentInstance.closed.subscribe(spy);
    fixture.nativeElement.querySelector('.ws-panel__close-btn').click();

    expect(spy).toHaveBeenCalled();
  });

  it('should group members into admins and regular members', () => {
    const fixture = openPanel();

    const groups = fixture.nativeElement.querySelectorAll('.ws-panel__member-group-title');
    expect(groups[0]?.textContent).toContain('ADMINS');
    expect(groups[1]?.textContent).toContain('MIEMBROS');
    expect(fixture.nativeElement.querySelectorAll('.ws-panel__member-item').length).toBe(3);
  });

  it('should filter members by search query', () => {
    const fixture = openPanel();

    fixture.componentInstance.memberSearchQuery.set('lucía');
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelectorAll('.ws-panel__member-item').length).toBe(1);
    expect(fixture.nativeElement.querySelector('.ws-panel__member-name')?.textContent).toContain(
      'Lucía'
    );
  });

  it('should display "(tú)" next to the current user', () => {
    const fixture = openPanel({ currentUserId: 'u-3' });

    const youLabels = fixture.nativeElement.querySelectorAll('.ws-panel__member-you');
    expect(youLabels.length).toBe(1);
  });

  it('should show remove buttons for an owner on admin and member rows', () => {
    const fixture = openPanel({ currentUserId: 'u-1' });

    expect(fixture.nativeElement.querySelectorAll('.ws-panel__member-remove').length).toBe(2);
  });

  it('should show a remove button for an admin only on regular member rows', () => {
    const fixture = openPanel({ currentUserId: 'u-2' });

    const buttons = fixture.nativeElement.querySelectorAll('.ws-panel__member-remove');
    expect(buttons.length).toBe(1);
    expect(buttons[0]?.getAttribute('aria-label')).toBe('Eliminar a Lucía Vega');
  });

  it('should not show remove buttons for a regular member', () => {
    const fixture = openPanel({ currentUserId: 'u-3' });

    expect(fixture.nativeElement.querySelectorAll('.ws-panel__member-remove').length).toBe(0);
  });

  it('should ask for inline confirmation and emit removeMemberRequested', () => {
    const fixture = openPanel({ currentUserId: 'u-1' });
    const spy = jest.fn();
    fixture.componentInstance.removeMemberRequested.subscribe(spy);

    fixture.nativeElement.querySelector('.ws-panel__member-remove').click();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.ws-panel__member-confirm')).toBeTruthy();
    expect(fixture.nativeElement.querySelectorAll('.ws-panel__member-remove').length).toBe(0);

    fixture.nativeElement.querySelector('.ws-panel__member-confirm-btn--danger').click();
    fixture.detectChanges();

    expect(spy).toHaveBeenCalledWith(mockMembers[1]);
    expect(fixture.nativeElement.querySelector('.ws-panel__member-confirm')).toBeNull();
  });

  it('should cancel the confirmation without emitting', () => {
    const fixture = openPanel({ currentUserId: 'u-1' });
    const spy = jest.fn();
    fixture.componentInstance.removeMemberRequested.subscribe(spy);

    fixture.nativeElement.querySelector('.ws-panel__member-remove').click();
    fixture.detectChanges();
    fixture.nativeElement.querySelector('.ws-panel__member-confirm-btn').click();
    fixture.detectChanges();

    expect(spy).not.toHaveBeenCalled();
    expect(fixture.nativeElement.querySelector('.ws-panel__member-confirm')).toBeNull();
  });

  it('should emit copyInviteRequested when copying the invite link', () => {
    const fixture = create();
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('workspace', mockWorkspace);
    fixture.detectChanges();

    const spy = jest.fn();
    fixture.componentInstance.copyInviteRequested.subscribe(spy);
    const row = Array.from(
      fixture.nativeElement.querySelectorAll('.ws-panel__about-row--button')
    ).find((el: Element) => el.textContent?.includes('invitación'));
    (row as HTMLElement).click();

    expect(spy).toHaveBeenCalled();
  });

  it('should hide the invite row when there is no invite code', () => {
    const fixture = create();
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('workspace', { ...mockWorkspace, inviteCode: undefined });
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.ws-panel__about-row--button')).toBeNull();
  });

  it('should show the load error with a retry action', () => {
    const fixture = openPanel();
    fixture.componentRef.setInput('loadError', 'No se pudieron cargar los miembros.');
    fixture.detectChanges();

    const spy = jest.fn();
    fixture.componentInstance.retryRequested.subscribe(spy);
    fixture.nativeElement.querySelector('.ws-panel__retry-btn').click();

    expect(spy).toHaveBeenCalled();
  });

  it('should show the loading spinner while members load', () => {
    const fixture = openPanel();
    fixture.componentRef.setInput('isLoading', true);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.ws-panel__spinner')).toBeTruthy();
    expect(fixture.nativeElement.querySelector('.ws-panel__member-item')).toBeNull();
  });
});
