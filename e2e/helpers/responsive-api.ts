import { Page } from '@playwright/test';

export async function mockResponsiveApi(page: Page) {
  const user = {
    id: 'user-1',
    name: 'Ada Lovelace Engineering Collaboration',
    username: 'ada',
    email: 'ada@example.test',
  };
  const workspaces = [
    { id: 'workspace-1', name: 'Engineering', role: 'MEMBER' },
    { id: 'workspace-2', name: 'Design', role: 'MEMBER' },
  ];
  const task = (
    id: string,
    workspaceId: string,
    channelId: string | null,
    createdBy = user.id
  ) => ({
    id,
    workspaceId,
    channelId,
    code: id,
    title: id,
    createdBy,
    assignees: [],
    status: 'TODO',
    priority: 'MEDIUM',
    createdAt: '2026-09-20',
    updatedAt: '2026-09-20',
  });
  const tasks = [
    { ...task('SYN-101', 'workspace-1', 'channel-1'), messageId: 'message-1' },
    task('SYN-102', 'workspace-1', 'channel-2'),
    task('SYN-103', 'workspace-1', null),
    task('SYN-104', 'workspace-1', 'channel-1', 'user-2'),
    task('SYN-201', 'workspace-2', 'channel-3'),
  ];
  await page.addInitScript(() => {
    localStorage.setItem('auth_token', 'browser-test-token');
    localStorage.setItem('selected_workspace_id', JSON.stringify('workspace-2'));
  });
  await page.route('**/api/v1/**', async route => {
    const url = new URL(route.request().url());
    const path = url.pathname;
    if (path === '/api/v1/users/me') return route.fulfill({ json: user });
    if (path.startsWith('/api/v1/files/workspace/')) {
      return route.fulfill({
        json: [
          {
            id: 'file-1',
            workspaceId: 'workspace-2',
            type: 'FILE',
            parentId: null,
            name: 'release-planning-document-with-a-long-filename.pdf',
            fileSize: 1024,
            mimeType: 'application/pdf',
            createdBy: user.id,
            favorite: false,
            url: null,
            thumbnailUrl: null,
            category: null,
            createdAt: '2026-09-20T10:00:00',
            updatedAt: '2026-09-20T10:00:00',
          },
        ],
      });
    }
    if (path.startsWith('/api/v1/workspaces/invite/'))
      return route.fulfill({
        json: {
          id: 'workspace-1',
          name: 'Engineering',
          memberCount: 2,
        },
      });
    if (path === '/api/v1/workspaces') return route.fulfill({ json: workspaces });
    if (path.endsWith('/tasks')) {
      const workspaceId = path.split('/')[4];
      const channelId = url.searchParams.get('channelId');
      return route.fulfill({
        json: tasks.filter(
          t => t.workspaceId === workspaceId && (!channelId || t.channelId === channelId)
        ),
      });
    }
    if (path.endsWith('/members'))
      return route.fulfill({
        json: [
          {
            id: 'member-1',
            userId: user.id,
            name: user.name,
            username: user.username,
            roleName: 'MEMBER',
            isActive: true,
          },
          {
            id: 'member-2',
            userId: 'user-2',
            name: 'Grace',
            username: 'grace',
            roleName: 'MEMBER',
            isActive: true,
          },
        ],
      });
    if (path === '/api/v1/channels')
      return route.fulfill({
        json: [
          {
            id: 'channel-1',
            name: 'release-planning',
            description: 'Release coordination',
            visibility: 'PUBLIC',
            createdBy: user.id,
          },
          {
            id: 'channel-2',
            name: 'other-channel',
            description: '',
            visibility: 'PUBLIC',
            createdBy: user.id,
          },
        ],
      });
    if (path.endsWith('/conversations/direct'))
      return route.fulfill({
        json: [
          {
            id: 'direct-1',
            workspaceId: 'workspace-1',
            participantIds: ['user-1', 'user-2'],
            pinned: false,
          },
        ],
      });
    if (path.endsWith('/messages'))
      return route.fulfill({
        json: [
          {
            id: 'message-1',
            conversationId: 'channel-1',
            workspaceId: 'workspace-1',
            userId: user.id,
            content: 'Release checklist',
            messageType: 'TEXT',
            parentId: null,
            createdAt: '2026-09-20T10:00:00',
            updatedAt: '2026-09-20T10:00:00',
            pinned: false,
            contentDeleted: false,
            edited: false,
            files: [],
            replyCount: 0,
          },
        ],
      });
    if (path.endsWith('/pins'))
      return route.fulfill({
        json: { messages: [], totalCount: 0, hasMore: false, canManage: false },
      });
    if (path.includes('/notifications'))
      return route.fulfill({ json: { content: [], totalElements: 0, last: true } });
    return route.fulfill({ json: [] });
  });
}
