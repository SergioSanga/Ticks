import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { WorkspaceService } from '../../services/workspace.service';
import { WorkspaceStore } from '../../store/workspace.store';
import { WorkspaceSelectComponent } from './workspace-select.component';

describe('WorkspaceSelectComponent', () => {
  let store: InstanceType<typeof WorkspaceStore>;
  let workspaceService: WorkspaceService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [WorkspaceSelectComponent],
      providers: [
        provideHttpClient(),
        provideRouter([]),
        {
          provide: WorkspaceService,
          useValue: {
            getWorkspaces: jest.fn(),
            getWorkspaceByInviteCode: jest.fn(),
            joinWorkspace: jest.fn(),
          },
        },
      ],
    });

    store = TestBed.inject(WorkspaceStore);
    workspaceService = TestBed.inject(WorkspaceService);
  });

  it('loads workspaces on init', async () => {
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

    const fixture = TestBed.createComponent(WorkspaceSelectComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(workspaceService.getWorkspaces).toHaveBeenCalled();
    expect(store.workspaces()).toHaveLength(1);
    expect(fixture.nativeElement.textContent).toContain('Acme');
  });

  it('delegates workspace selection to the store', async () => {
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
    const selectSpy = jest.spyOn(store, 'selectWorkspace').mockResolvedValue(undefined);

    const fixture = TestBed.createComponent(WorkspaceSelectComponent);
    fixture.detectChanges();
    await fixture.whenStable();

    fixture.componentInstance.onSelectWorkspace('workspace-1');

    expect(selectSpy).toHaveBeenCalledWith(
      expect.objectContaining({
        id: 'workspace-1',
        name: 'Acme',
      })
    );
  });

  it('exposes store state via computed signals', async () => {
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

    const fixture = TestBed.createComponent(WorkspaceSelectComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const component = fixture.componentInstance;
    expect(component.isLoading()).toBe(false);
    expect(component.hasWorkspaces()).toBe(true);
    expect(component.workspaces()).toHaveLength(1);
    expect(component.error()).toBeNull();
  });

  it('calls loadWorkspaces on retry', async () => {
    jest.spyOn(workspaceService, 'getWorkspaces').mockReturnValue(of([]));

    const fixture = TestBed.createComponent(WorkspaceSelectComponent);
    fixture.detectChanges();
    await fixture.whenStable();

    fixture.componentInstance.onRetry();

    expect(workspaceService.getWorkspaces).toHaveBeenCalledTimes(2);
  });
});
