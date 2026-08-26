import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap } from '@angular/router';
import { of } from 'rxjs';
import { WorkspaceStore } from '../../store/workspace.store';
import { WorkspaceService } from '../../services/workspace.service';
import { JoinComponent } from './join.component';

describe('JoinComponent', () => {
  let router: Router;
  let store: WorkspaceStore;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [JoinComponent],
      providers: [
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
          provide: WorkspaceService,
          useValue: {
            getWorkspaceByInviteCode: jest.fn(),
            joinWorkspace: jest.fn(),
          },
        },
      ],
    });

    router = TestBed.inject(Router);
    store = TestBed.inject(WorkspaceStore);
  });

  it('delegates copy, join, and continue actions to the workspace store', () => {
    const component = TestBed.createComponent(JoinComponent).componentInstance;
    const retrySpy = jest.spyOn(store, 'retry').mockResolvedValue(undefined);
    const copySpy = jest.spyOn(store, 'copyInviteLink').mockResolvedValue(true);
    const joinSpy = jest.spyOn(store, 'joinWorkspace').mockResolvedValue(true);
    const continueSpy = jest.spyOn(store, 'continueToChat').mockResolvedValue(undefined);

    component.retry();
    component.onCopyInviteLink();
    component.onJoin();
    component.onContinue();

    expect(retrySpy).toHaveBeenCalled();
    expect(copySpy).toHaveBeenCalled();
    expect(joinSpy).toHaveBeenCalled();
    expect(continueSpy).toHaveBeenCalled();
    expect(router.navigate).not.toHaveBeenCalled();
  });
});
