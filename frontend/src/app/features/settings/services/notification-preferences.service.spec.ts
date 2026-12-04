import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { NotificationPreferencesService } from './notification-preferences.service';

describe('NotificationPreferencesService', () => {
  let service: NotificationPreferencesService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(NotificationPreferencesService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('loads and updates a workspace reply preference', () => {
    service.getPreference('workspace-1').subscribe();
    const get = http.expectOne('/api/v1/notifications/preferences/workspace-1');
    expect(get.request.method).toBe('GET');
    get.flush({ workspaceId: 'workspace-1', notifyOnReplies: true });

    service.updatePreference('workspace-1', { notifyOnReplies: false }).subscribe();
    const patch = http.expectOne('/api/v1/notifications/preferences/workspace-1');
    expect(patch.request.method).toBe('PATCH');
    expect(patch.request.body).toEqual({ notifyOnReplies: false });
    patch.flush({ workspaceId: 'workspace-1', notifyOnReplies: false });
  });
});
