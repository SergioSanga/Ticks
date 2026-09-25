import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter, Router } from '@angular/router';
import { AuthStore } from '../../../auth/store/auth.store';
import { WorkspaceStore } from '../../store/workspace.store';
import { CreateWorkspaceComponent } from './create-workspace.component';

describe('CreateWorkspaceComponent', () => {
  let workspaceStore: { createWorkspace: jest.Mock; error: jest.Mock };
  let router: Router;

  beforeEach(async () => {
    workspaceStore = {
      createWorkspace: jest.fn().mockResolvedValue(true),
      error: jest.fn().mockReturnValue(null),
    };

    await TestBed.configureTestingModule({
      imports: [CreateWorkspaceComponent],
      providers: [
        provideHttpClient(),
        provideRouter([]),
        { provide: WorkspaceStore, useValue: workspaceStore },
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
    const fixture = create();
    fixture.componentInstance.workspaceName.set('Acme');

    await fixture.componentInstance.onSubmit();
    await fixture.whenStable();

    expect(workspaceStore.createWorkspace).toHaveBeenCalledWith('Acme');
    expect(router.navigate).toHaveBeenCalledWith(['/workspace/select']);
  });
});
