import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { ChannelDetailsPanelComponent } from './channel-details-panel.component';
import { Channel, ChannelDetailsTab, ChannelMemberDetail } from '../../models/channel.model';
import { MessageService } from '../../../message/services/message.service';

const mockChannel: Channel = {
  id: 'ch-1',
  name: 'general',
  description: 'Canal principal del equipo',
  memberCount: 8,
  isPrivate: false,
  isFavorite: false,
  isJoined: true,
  createdBy: 'u-1',
  createdAt: '2023-01-12T00:00:00',
  updatedAt: '2023-06-15T00:00:00',
};

const mockMembers: ChannelMemberDetail[] = [
  {
    userId: 'u-1',
    name: 'Ana García',
    username: 'anag',
    role: 'OWNER',
    joinedAt: '2023-01-12T00:00:00',
    isActive: true,
    initials: 'AG',
    color: 'blurple',
  },
  {
    userId: 'u-2',
    name: 'Carlos Moreno',
    username: 'carlosm',
    role: 'MEMBER',
    joinedAt: '2023-02-01T00:00:00',
    isActive: true,
    initials: 'CM',
    color: 'green',
  },
];

describe('ChannelDetailsPanelComponent', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ChannelDetailsPanelComponent],
      providers: [
        {
          provide: MessageService,
          useValue: { getConversationFiles: jest.fn().mockReturnValue(of([])) },
        },
      ],
    }).compileComponents();
  });

  function create(): ReturnType<typeof TestBed.createComponent<ChannelDetailsPanelComponent>> {
    return TestBed.createComponent(ChannelDetailsPanelComponent);
  }

  it('should create', () => {
    const fixture = create();
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('should not render panel when closed', () => {
    const fixture = create();
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('.channel-panel')).toBeNull();
  });

  it('should render panel when open', () => {
    const fixture = create();
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('channel', mockChannel);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('.channel-panel')).not.toBeNull();
  });

  it('should display channel name', () => {
    const fixture = create();
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('channel', mockChannel);
    fixture.detectChanges();
    const name = fixture.nativeElement.querySelector('.channel-panel__name');
    expect(name?.textContent?.trim()).toBe('general');
  });

  it('should display channel description in about tab', () => {
    const fixture = create();
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('channel', mockChannel);
    fixture.detectChanges();
    const aboutText = fixture.nativeElement.querySelector('.channel-panel__about-text');
    expect(aboutText?.textContent?.trim()).toBe('Canal principal del equipo');
  });

  it('should render members in members tab', () => {
    const fixture = create();
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('channel', mockChannel);
    fixture.componentRef.setInput('members', mockMembers);
    fixture.detectChanges();

    fixture.componentInstance.setTab('members');
    fixture.detectChanges();

    const memberItems = fixture.nativeElement.querySelectorAll('.channel-panel__member-item');
    expect(memberItems.length).toBe(2);
  });

  it('should open on the members tab when the tab input is members', () => {
    const fixture = create();
    fixture.componentRef.setInput('tab', ChannelDetailsTab.Members);
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('channel', mockChannel);
    fixture.componentRef.setInput('members', mockMembers);
    fixture.detectChanges();

    expect(fixture.componentInstance.activeTab()).toBe(ChannelDetailsTab.Members);
    fixture.detectChanges();
    const memberItems = fixture.nativeElement.querySelectorAll('.channel-panel__member-item');
    expect(memberItems.length).toBe(2);
  });

  it('should group members into admins and regular members', () => {
    const fixture = create();
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('channel', mockChannel);
    fixture.componentRef.setInput('members', mockMembers);
    fixture.detectChanges();

    fixture.componentInstance.setTab('members');
    fixture.detectChanges();

    const groups = fixture.nativeElement.querySelectorAll('.channel-panel__member-group-title');
    expect(groups[0]?.textContent).toContain('ADMINS');
    expect(groups[1]?.textContent).toContain('MIEMBROS');
  });

  it('should emit closed when close button is clicked', () => {
    const fixture = create();
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('channel', mockChannel);
    fixture.detectChanges();

    const spy = jest.fn();
    fixture.componentInstance.closed.subscribe(spy);

    const closeBtn = fixture.nativeElement.querySelector('.channel-panel__close-btn');
    closeBtn.click();

    expect(spy).toHaveBeenCalled();
  });

  it('should display "(tú)" next to current user', () => {
    const fixture = create();
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('channel', mockChannel);
    fixture.componentRef.setInput('members', mockMembers);
    fixture.componentRef.setInput('currentUserId', 'u-1');
    fixture.detectChanges();

    fixture.componentInstance.setTab('members');
    fixture.detectChanges();

    const youLabels = fixture.nativeElement.querySelectorAll('.channel-panel__member-you');
    expect(youLabels.length).toBe(1);
  });

  it('should show the empty state for the files tab', () => {
    const fixture = create();
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('channel', mockChannel);
    fixture.detectChanges();

    fixture.componentInstance.setTab('files');
    fixture.detectChanges();

    const placeholder = fixture.nativeElement.querySelector('.channel-panel__placeholder');
    expect(placeholder?.textContent?.trim()).toBe(
      'Todavía no se compartieron archivos en este canal.'
    );
  });

  it('should resolve creator name from members list', () => {
    const fixture = create();
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('channel', mockChannel);
    fixture.componentRef.setInput('members', mockMembers);
    fixture.componentRef.setInput('currentUserId', 'u-1');
    fixture.detectChanges();

    expect(fixture.componentInstance.creatorName()).toBe('Ana García');
  });

  it('should display workspace name when provided', () => {
    const fixture = create();
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('channel', mockChannel);
    fixture.componentRef.setInput('workspaceName', 'Mi Workspace');
    fixture.detectChanges();

    const rows = fixture.nativeElement.querySelectorAll('.channel-panel__about-row');
    const workspaceRow = Array.from(rows).find((row: Element) =>
      row.textContent?.includes('Mi Workspace')
    );
    expect(workspaceRow).toBeTruthy();
  });

  it('should show leave button when isMember is true', () => {
    const fixture = create();
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('channel', mockChannel);
    fixture.componentRef.setInput('isMember', true);
    fixture.componentRef.setInput('currentUserId', 'u-1');
    fixture.detectChanges();

    const leaveBtn = fixture.nativeElement.querySelector('.channel-panel__action-btn--leave');
    expect(leaveBtn).toBeTruthy();
  });

  it('should not show leave button when isMember is false', () => {
    const fixture = create();
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('channel', mockChannel);
    fixture.componentRef.setInput('isMember', false);
    fixture.componentRef.setInput('currentUserId', 'u-1');
    fixture.detectChanges();

    const leaveBtn = fixture.nativeElement.querySelector('.channel-panel__action-btn--leave');
    expect(leaveBtn).toBeNull();
  });

  it('should show delete button when current user is OWNER', () => {
    const fixture = create();
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('channel', mockChannel);
    fixture.componentRef.setInput('members', mockMembers);
    fixture.componentRef.setInput('isMember', true);
    fixture.componentRef.setInput('currentUserId', 'u-1');
    fixture.detectChanges();

    const deleteBtn = fixture.nativeElement.querySelector('.channel-panel__action-btn--delete');
    expect(deleteBtn).toBeTruthy();
  });

  it('should not show delete button when current user is MEMBER', () => {
    const fixture = create();
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('channel', mockChannel);
    fixture.componentRef.setInput('members', mockMembers);
    fixture.componentRef.setInput('isMember', true);
    fixture.componentRef.setInput('currentUserId', 'u-2');
    fixture.detectChanges();

    const deleteBtn = fixture.nativeElement.querySelector('.channel-panel__action-btn--delete');
    expect(deleteBtn).toBeNull();
  });

  it('should emit leaveRequested when leave button is clicked', () => {
    const fixture = create();
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('channel', mockChannel);
    fixture.componentRef.setInput('isMember', true);
    fixture.componentRef.setInput('currentUserId', 'u-1');
    fixture.detectChanges();

    const spy = jest.fn();
    fixture.componentInstance.leaveRequested.subscribe(spy);

    const leaveBtn = fixture.nativeElement.querySelector('.channel-panel__action-btn--leave');
    leaveBtn.click();

    expect(spy).toHaveBeenCalled();
  });

  it('should emit deleteRequested when delete button is clicked', () => {
    const fixture = create();
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('channel', mockChannel);
    fixture.componentRef.setInput('members', mockMembers);
    fixture.componentRef.setInput('isMember', true);
    fixture.componentRef.setInput('currentUserId', 'u-1');
    fixture.detectChanges();

    const spy = jest.fn();
    fixture.componentInstance.deleteRequested.subscribe(spy);

    const deleteBtn = fixture.nativeElement.querySelector('.channel-panel__action-btn--delete');
    deleteBtn.click();

    expect(spy).toHaveBeenCalled();
  });

  it('should show add button when channel is private and user is OWNER', () => {
    const fixture = create();
    const privateChannel = { ...mockChannel, isPrivate: true };
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('channel', privateChannel);
    fixture.componentRef.setInput('members', mockMembers);
    fixture.componentRef.setInput('isMember', true);
    fixture.componentRef.setInput('currentUserId', 'u-1');
    fixture.detectChanges();

    const addBtn = fixture.nativeElement.querySelector('.channel-panel__action-btn--add');
    expect(addBtn).toBeTruthy();
  });

  it('should not show add button when channel is public', () => {
    const fixture = create();
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('channel', mockChannel);
    fixture.componentRef.setInput('members', mockMembers);
    fixture.componentRef.setInput('isMember', true);
    fixture.componentRef.setInput('currentUserId', 'u-1');
    fixture.detectChanges();

    const addBtn = fixture.nativeElement.querySelector('.channel-panel__action-btn--add');
    expect(addBtn).toBeNull();
  });

  it('should not show add button when user is MEMBER', () => {
    const fixture = create();
    const privateChannel = { ...mockChannel, isPrivate: true };
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('channel', privateChannel);
    fixture.componentRef.setInput('members', mockMembers);
    fixture.componentRef.setInput('isMember', true);
    fixture.componentRef.setInput('currentUserId', 'u-2');
    fixture.detectChanges();

    const addBtn = fixture.nativeElement.querySelector('.channel-panel__action-btn--add');
    expect(addBtn).toBeNull();
  });

  it('should emit addMemberRequested when add button is clicked', () => {
    const fixture = create();
    const privateChannel = { ...mockChannel, isPrivate: true };
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('channel', privateChannel);
    fixture.componentRef.setInput('members', mockMembers);
    fixture.componentRef.setInput('isMember', true);
    fixture.componentRef.setInput('currentUserId', 'u-1');
    fixture.detectChanges();

    const spy = jest.fn();
    fixture.componentInstance.addMemberRequested.subscribe(spy);

    const addBtn = fixture.nativeElement.querySelector('.channel-panel__action-btn--add');
    addBtn.click();

    expect(spy).toHaveBeenCalled();
  });
});
