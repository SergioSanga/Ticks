import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { of } from 'rxjs';
import { MessageSearchService } from './message-search.service';
import { MessageService } from './message.service';

describe('MessageSearchService filters', () => {
  let http: HttpTestingController;
  let service: MessageSearchService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: MessageService, useValue: { getWorkspaceMembers: () => of([]) } },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    service = TestBed.inject(MessageSearchService);
  });
  afterEach(() => http.verify());

  it('combines channel, dates and author in a workspace-scoped request', () => {
    service
      .search('workspace', {
        query: 'hello',
        channel: 'channel',
        from: '2026-09-01',
        to: '2026-09-10',
        author: 'me',
        page: 0,
        size: 20,
      })
      .subscribe();
    const request = http.expectOne(req => req.url.endsWith('/messages/search'));
    expect(request.request.url).not.toContain('/conversations/');
    expect(request.request.headers.get('X-Workspace-Id')).toBe('workspace');
    for (const [key, value] of Object.entries({
      channel: 'channel',
      from: '2026-09-01',
      to: '2026-09-10',
      author: 'me',
    })) {
      expect(request.request.params.get(key)).toBe(value);
    }
    request.flush({ content: [], last: true });
  });

  it('omits inactive filters', () => {
    service.search('workspace', { query: 'hello', author: 'all', page: 0, size: 20 }).subscribe();
    const request = http.expectOne(req => req.url.endsWith('/messages/search'));
    for (const key of ['channel', 'from', 'to', 'author'])
      expect(request.request.params.has(key)).toBe(false);
    request.flush({ content: [], last: true });
  });

  it('posts the AI search with workspace context and body filters', () => {
    let page: unknown;
    service
      .searchAi('workspace', {
        query: '  docker  ',
        author: 'me',
        channel: 'channel',
        from: '2026-09-01',
        to: '2026-09-10',
      })
      .subscribe(value => (page = value));
    const request = http.expectOne(req => req.url.endsWith('/messages/search/ai'));
    expect(request.request.method).toBe('POST');
    expect(request.request.headers.get('X-Workspace-Id')).toBe('workspace');
    expect(request.request.body).toEqual({
      query: 'docker',
      topK: 20,
      author: 'me',
      channel: 'channel',
      from: '2026-09-01',
      to: '2026-09-10',
    });
    request.flush({ content: [], totalElements: 0, totalPages: 1, number: 0, last: true });
    expect(page).toEqual({
      content: [],
      totalElements: 0,
      totalPages: 1,
      pageNumber: 0,
      last: true,
    });
  });

  it('omits inactive filters in the AI search body', () => {
    service.searchAi('workspace', { query: 'hello', author: 'all' }).subscribe();
    const request = http.expectOne(req => req.url.endsWith('/messages/search/ai'));
    expect(request.request.body).toEqual({ query: 'hello', topK: 20 });
    request.flush({ content: [], totalElements: 0, totalPages: 1, number: 0, last: true });
  });
});
