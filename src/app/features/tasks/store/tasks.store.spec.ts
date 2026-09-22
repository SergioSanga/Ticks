import { TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { of, Subject, throwError } from 'rxjs';
import { TasksStore } from './tasks.store';
import { TasksService, TaskDto } from '../services/tasks.service';
import { WorkspaceStore } from '../../workspace/store/workspace.store';
import { AuthStore } from '../../auth/store/auth.store';

const task = (id: string, channelId = 'channel-1'): TaskDto => ({
  id,
  channelId,
  workspaceId: 'workspace-1',
  code: id,
  title: id,
  status: 'TODO',
  priority: 'MEDIUM',
  createdBy: 'user-1',
  assignees: [],
  createdAt: '2026-09-20',
  updatedAt: '2026-09-20',
});

describe('TasksStore chat context', () => {
  const workspace = signal<{ id: string } | null>({ id: 'workspace-1' });
  const api = { getTasks: jest.fn(), createTask: jest.fn(), updateTask: jest.fn() };
  let store: InstanceType<typeof TasksStore>;

  beforeEach(() => {
    jest.clearAllMocks();
    workspace.set({ id: 'workspace-1' });
    TestBed.configureTestingModule({
      providers: [
        TasksStore,
        { provide: TasksService, useValue: api },
        { provide: WorkspaceStore, useValue: { selectedWorkspace: workspace } },
        { provide: AuthStore, useValue: { user: signal({ id: 'user-1' }) } },
      ],
    });
    store = TestBed.inject(TasksStore);
  });

  it('loads channel tasks with the existing workspace API and updates counts', async () => {
    api.getTasks.mockReturnValue(of([task('SYN-1')]));
    await store.loadTasks('ALL', 'channel-1');
    expect(api.getTasks).toHaveBeenCalledWith('workspace-1', 'ALL', 'channel-1');
    expect(store.filteredTasks().map(t => t.id)).toEqual(['SYN-1']);
    expect(store.counts().all).toBe(1);
  });

  it('clears old tasks during loading and on permission errors', async () => {
    api.getTasks.mockReturnValueOnce(of([task('SYN-1')]));
    await store.loadTasks();
    const pending = new Subject<TaskDto[]>();
    api.getTasks.mockReturnValue(pending);
    const loading = store.loadTasks('ALL', 'channel-2');
    expect(store.tasks()).toEqual([]);
    expect(store.isLoading()).toBe(true);
    pending.error(new HttpErrorResponse({ status: 403, error: { message: 'Sin permiso' } }));
    await loading;
    expect(store.tasks()).toEqual([]);
    expect(store.error()).toBe('Sin permiso');
    expect(store.isLoading()).toBe(false);
  });

  it('ignores a stale response after switching workspace and channel', async () => {
    const first = new Subject<TaskDto[]>();
    api.getTasks.mockReturnValueOnce(first).mockReturnValueOnce(of([task('SYN-2', 'channel-2')]));
    const loading = store.loadTasks('ALL', 'channel-1');
    workspace.set({ id: 'workspace-2' });
    await store.loadTasks('ALL', 'channel-2');
    first.next([task('SYN-1')]);
    first.complete();
    await loading;
    expect(store.tasks().map(t => t.id)).toEqual(['SYN-2']);
    expect(store.channelId()).toBe('channel-2');
  });

  it('reset invalidates requests and removes old filters', async () => {
    const pending = new Subject<TaskDto[]>();
    api.getTasks.mockReturnValue(pending);
    const loading = store.loadTasks('ALL', 'channel-1');
    store.setSearchQuery('old search');
    store.reset();
    pending.next([task('SYN-1')]);
    await loading;
    expect(store.tasks()).toEqual([]);
    expect(store.searchQuery()).toBe('');
    expect(store.channelId()).toBeNull();
  });

  it('retries errors and displays an empty successful response', async () => {
    api.getTasks
      .mockReturnValueOnce(throwError(() => new Error('Unavailable')))
      .mockReturnValueOnce(of([]));
    await store.loadTasks();
    expect(store.error()).toBe('Unavailable');
    await store.loadTasks();
    expect(store.error()).toBeNull();
    expect(store.tasks()).toEqual([]);
    expect(store.isLoading()).toBe(false);
  });

  it('does not show newly created tasks from another channel', async () => {
    api.getTasks.mockReturnValue(of([]));
    await store.loadTasks('ALL', 'channel-1');
    api.createTask.mockReturnValue(of(task('SYN-2', 'channel-2')));
    expect(await store.createTask({ code: 'SYN-2', title: 'Another channel' })).toBe(true);
    expect(store.tasks()).toEqual([]);
  });

  it('clears tasks when no workspace is selected', async () => {
    api.getTasks.mockReturnValue(of([task('SYN-1')]));
    await store.loadTasks();
    workspace.set(null);
    await store.loadTasks();
    expect(store.tasks()).toEqual([]);
    expect(store.isLoading()).toBe(false);
    expect(api.getTasks).toHaveBeenCalledTimes(1);
  });
  it('ignores creation responses after changing the task context', async () => {
    api.getTasks.mockReturnValue(of([]));
    await store.loadTasks('ALL', 'channel-1');
    const pending = new Subject<TaskDto>();
    api.createTask.mockReturnValue(pending);
    const creating = store.createTask({ code: 'SYN-1', title: 'Old workspace' });
    workspace.set({ id: 'workspace-2' });
    await store.loadTasks();
    pending.next(task('SYN-1'));
    await creating;
    expect(store.tasks()).toEqual([]);
    expect(store.error()).toBeNull();
  });
});
