import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter, Router } from '@angular/router';
import { of } from 'rxjs';
import { WorkspaceService } from '../../services/workspace.service';
import { AuthStore } from '../../../auth/store/auth.store';
import { CreateWorkspaceComponent } from './create-workspace.component';

describe('CreateWorkspaceComponent', () => {
  let workspaceService: { createWorkspace: jest.Mock };
  let router: Router;

  beforeEach(async () => {
    workspaceService = {
      createWorkspace: jest.fn(),
    };

    await TestBed.configureTestingModule({
      imports: [CreateWorkspaceComponent],
      providers: [
        provideHttpClient(),
        provideRouter([]),
        { provide: WorkspaceService, useValue: workspaceService },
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
    }).compileComponents();

    router = TestBed.inject(Router);
    jest.spyOn(router, 'navigate').mockResolvedValue(true);
  });

  function create(): ReturnType<typeof TestBed.createComponent<CreateWorkspaceComponent>> {
    const fixture = TestBed.createComponent(CreateWorkspaceComponent);
    fixture.detectChanges();
    return fixture;
  }

  it('should create', () => {
    expect(create().componentInstance).toBeTruthy();
  });

  it('should navigate to the invite confirmation page after creating a workspace', async () => {
    workspaceService.createWorkspace.mockReturnValue(
      of({
        id: 'workspace-1',
        name: 'Acme',
        ownerId: 'user-1',
        createdAt: new Date(),
        updatedAt: new Date(),
        inviteCode: 'acme-invite',
      })
    );

    const fixture = create();
    fixture.componentInstance.workspaceName.set('Acme');

    fixture.componentInstance.onSubmit();
    await fixture.whenStable();

    expect(workspaceService.createWorkspace).toHaveBeenCalledWith({ name: 'Acme' });
    expect(router.navigate).toHaveBeenCalledWith(['/workspace', 'join', 'acme-invite']);
  });
});
