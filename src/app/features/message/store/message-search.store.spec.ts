import { TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { of, Subject } from 'rxjs';
import { MessageSearchStore } from './message-search.store';
import { MessageStore } from './message.store';
import { MessageSearchService } from '../services/message-search.service';
import { WorkspaceStore } from '../../workspace/store/workspace.store';
import { MessageSearchPage } from '../models/message-search.model';

describe('MessageSearchStore filters', () => {
  const filters = {
    query: 'hello',
    channel: 'channel',
    from: '2026-09-01',
    to: '2026-09-10',
    author: 'all' as const,
  };
  const search = jest.fn();
  let store: InstanceType<typeof MessageSearchStore>;
  beforeEach(() => {
    search.mockReset().mockReturnValue(of({ content: [], totalElements: 0, last: true }));
    TestBed.configureTestingModule({
      providers: [
        { provide: WorkspaceStore, useValue: { selectedWorkspace: signal({ id: 'workspace' }) } },
        { provide: MessageStore, useValue: { activeChannelName: signal('General') } },
        { provide: MessageSearchService, useValue: { search } },
      ],
    });
    store = TestBed.inject(MessageSearchStore);
  });
  it('forwards all filters without requiring an active conversation', () => {
    store.applyFilters(filters);
    expect(search).toHaveBeenCalledWith('workspace', { ...filters, page: 0, size: 20 });
  });
  it.each([
    ['2026-09-11', '2026-09-10'],
    ['2026-02-30', '2026-09-10'],
    ['invalid', ''],
  ])('rejects invalid dates %s / %s', (from, to) => {
    store.applyFilters({ ...filters, from, to });
    expect(search).not.toHaveBeenCalled();
    expect(store.error()).toBeTruthy();
  });
  it('ignores an older response after filters change', async () => {
    const oldResponse = new Subject<MessageSearchPage>();
    search.mockReturnValueOnce(oldResponse);
    store.applyFilters(filters);
    store.applyFilters({ ...filters, channel: 'other' });
    await Promise.resolve();
    oldResponse.next({ content: [], totalElements: 99, last: true });
    await Promise.resolve();
    expect(store.totalElements()).toBe(0);
  });
  it('invalidates requests when clearing the search', async () => {
    const response = new Subject<MessageSearchPage>();
    search.mockReturnValue(response);
    store.applyFilters(filters);
    store.clear();
    response.next({ content: [], totalElements: 99, last: true });
    await Promise.resolve();
    expect(store.totalElements()).toBe(0);
    expect(store.channel()).toBe('');
  });
});
