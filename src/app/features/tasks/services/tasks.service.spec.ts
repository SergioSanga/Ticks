import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TasksService } from './tasks.service';

describe('TasksService context', () => {
  let service: TasksService;
  let http: HttpTestingController;
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(TasksService);
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());

  it('sends workspace and channel without changing scope', () => {
    service.getTasks('workspace-1', 'PARTICIPATING', 'channel-1').subscribe();
    const req = http.expectOne(r => r.url.endsWith('/workspaces/workspace-1/tasks'));
    expect(req.request.headers.get('X-Workspace-Id')).toBe('workspace-1');
    expect(req.request.params.get('scope')).toBe('PARTICIPATING');
    expect(req.request.params.get('channelId')).toBe('channel-1');
    req.flush([]);
  });

  it('omits channel filtering for the workspace tasks page', () => {
    service.getTasks('workspace-1').subscribe();
    const req = http.expectOne(r => r.url.endsWith('/workspaces/workspace-1/tasks'));
    expect(req.request.params.has('channelId')).toBe(false);
    expect(req.request.params.get('scope')).toBe('ALL');
    req.flush([]);
  });
});
