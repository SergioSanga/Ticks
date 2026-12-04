import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { ActivatedRoute, Router, convertToParamMap } from '@angular/router';
import { of } from 'rxjs';
import { WorkspaceStore } from '../../store/workspace.store';
import { AuthStore } from '../../../auth/store/auth.store';
import { JoinComponent } from './join.component';

describe('JoinComponent', () => {
  let router: Router;
  let store: WorkspaceStore;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [JoinComponent],
      providers: [
        provideHttpClient(),
        {
          provide: ActivatedRoute,
          useValue: {
            paramMap: of(convertToParamMap({ code: 'acme-invite' })),
          },
        },
        {
          provide: Router,
          useValue: {
            navigate: jest.fn().mockResolvedValue(true),
          },
        },
        {
          provide: AuthStore,
          useValue: {
            user: jest.fn(() => ({
              id: 'user-1',
              name: 'Ana Garcia',
              username: 'ana',
              email: 'ana@example.com',
              status: 'online',
              createdAt: '',
              updatedAt: '',
            })),
            logout: jest.fn().mockResolvedValue(undefined),
          },
        },
      ],
    });

    router = TestBed.inject(Router);
    store = TestBed.inject(WorkspaceStore);
  });

  it('delegates copy, join, and continue actions to the workspace store', async () => {
    const component = TestBed.createComponent(JoinComponent).componentInstance;
    const retrySpy = jest.spyOn(store, 'retry').mockResolvedValue(undefined);
    const copySpy = jest.spyOn(store, 'copyInviteLink').mockResolvedValue(true);
    const joinSpy = jest.spyOn(store, 'joinWorkspace').mockResolvedValue(true);
    const continueSpy = jest.spyOn(store, 'continueToChat').mockResolvedValue(undefined);

    component.retry();
    component.onCopyInviteLink();
    await component.onJoin();
    component.onContinue();

    expect(retrySpy).toHaveBeenCalled();
    expect(copySpy).toHaveBeenCalled();
    expect(joinSpy).toHaveBeenCalled();
    expect(continueSpy).toHaveBeenCalled();
    expect(router.navigate).not.toHaveBeenCalled();
  });

  it('shows a success toast after joining a workspace', async () => {
    const component = TestBed.createComponent(JoinComponent).componentInstance;
    jest.spyOn(store, 'joinWorkspace').mockResolvedValue(true);
    jest.spyOn(store, 'isAlreadyMember').mockReturnValue(false);

    await component.onJoin();

    expect(component.toastVisible()).toBe(true);
    expect(component.toastMessage()).toBe('Te has unido al workspace');
  });

  it('shows an already member toast when the user is already a member', async () => {
    const component = TestBed.createComponent(JoinComponent).componentInstance;
    jest.spyOn(store, 'joinWorkspace').mockResolvedValue(true);
    jest.spyOn(store, 'isAlreadyMember').mockReturnValue(true);

    await component.onJoin();

    expect(component.toastVisible()).toBe(true);
    expect(component.toastMessage()).toBe('Ya eres miembro de este workspace');
  });

  it('does not show a toast when joining fails', async () => {
    const component = TestBed.createComponent(JoinComponent).componentInstance;
    jest.spyOn(store, 'joinWorkspace').mockResolvedValue(false);

    await component.onJoin();

    expect(component.toastVisible()).toBe(false);
    expect(component.toastMessage()).toBe('');
  });
});
