import { expect, Page, test } from '@playwright/test';

async function mockTasks(page: Page) {
  const user = { id: 'user-1', name: 'Ada', username: 'ada', email: 'ada@example.test' };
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
  let errorStatus = 0;
  let empty = false;
  const requests: { workspaceId: string; channelId: string | null; header: string | undefined }[] =
    [];
  await page.addInitScript(() => {
    localStorage.setItem('auth_token', 'browser-test-token');
    localStorage.setItem('selected_workspace_id', JSON.stringify('workspace-2'));
  });
  await page.route('**/api/v1/**', async route => {
    const url = new URL(route.request().url());
    const path = url.pathname;
    if (path === '/api/v1/users/me') return route.fulfill({ json: user });
    if (path === '/api/v1/workspaces') return route.fulfill({ json: workspaces });
    if (path.endsWith('/tasks')) {
      const workspaceId = path.split('/')[4];
      const channelId = url.searchParams.get('channelId');
      requests.push({
        workspaceId,
        channelId,
        header: route.request().headers()['x-workspace-id'],
      });
      if (errorStatus)
        return route.fulfill({
          status: errorStatus,
          json: { message: 'No se pueden cargar las tareas.' },
        });
      return route.fulfill({
        json: empty
          ? []
          : tasks.filter(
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
  return {
    requests,
    fail: (status: number) => {
      errorStatus = status;
    },
    setEmpty: () => {
      empty = true;
    },
  };
}

const channelUrl = '/messages?workspaceId=workspace-1&channelId=channel-1';
const tasksUrl = '/tasks?workspaceId=workspace-1&channelId=channel-1&fromChat=true';

test('header opens existing channel tasks, reloads and returns to the same chat', async ({
  page,
}, testInfo) => {
  const api = await mockTasks(page);
  await page.goto(channelUrl);
  const button = page
    .locator('app-chat-header')
    .getByRole('button', { name: 'Tareas', exact: true });
  await expect(button.locator('.chat-header__badge')).toHaveCount(0);
  await button.click();
  await expect(page).toHaveURL(
    /\/tasks\?workspaceId=workspace-1&channelId=channel-1&fromChat=true/
  );
  await expect(page.getByRole('table')).toContainText('SYN-101');
  await expect(page.getByRole('table')).toContainText('SYN-104');
  await expect(page.getByRole('table')).not.toContainText('SYN-102');
  await expect(page.getByRole('table')).not.toContainText('SYN-103');
  expect(api.requests.at(-1)).toEqual({
    workspaceId: 'workspace-1',
    channelId: 'channel-1',
    header: 'workspace-1',
  });
  await page.reload();
  await expect(page.getByRole('table')).toContainText('SYN-101');
  await page.screenshot({ path: testInfo.outputPath('channel-tasks.png'), fullPage: true });
  await page.getByRole('button', { name: 'Nueva tarea', exact: true }).last().click();
  await expect(
    page.getByRole('dialog', { name: 'Nueva tarea' }).locator('#channel-select')
  ).toHaveValue('channel-1');
  await page
    .getByRole('dialog', { name: 'Nueva tarea' })
    .getByRole('button', { name: 'Cancelar', exact: true })
    .click();
  await page.getByRole('button', { name: 'Volver al chat' }).click();
  await expect(page).toHaveURL(/\/messages\?workspaceId=workspace-1&channelId=channel-1/);
  await expect(page.locator('app-chat-header')).toContainText('release-planning');
  await page.goBack();
  await expect(page.getByRole('table')).toContainText('SYN-101');
});

test('viewing tasks preserves edit and delete permissions and message navigation', async ({
  page,
}) => {
  await mockTasks(page);
  await page.goto(tasksUrl);
  const other = page.getByRole('row').filter({ hasText: 'SYN-104' });
  await expect(other.getByRole('button', { name: 'Editar tarea' })).toHaveCount(0);
  await expect(other.getByRole('button', { name: 'Eliminar tarea' })).toHaveCount(0);
  await other.getByRole('button', { name: 'Ver tarea' }).click();
  await expect(page.getByRole('dialog').getByRole('button', { name: 'Editar tarea' })).toHaveCount(
    0
  );
  await page
    .getByRole('dialog')
    .getByRole('button', { name: 'Cerrar', exact: true })
    .first()
    .click();
  const own = page.getByRole('row').filter({ hasText: 'SYN-101' });
  await expect(own.getByRole('button', { name: 'Editar tarea' })).toBeVisible();
  await own.getByRole('button', { name: 'Ver tarea' }).click();
  await page.getByRole('button', { name: 'Ir al mensaje' }).click();
  await expect(page).toHaveURL(
    /workspaceId=workspace-1&conversationId=channel-1&messageId=message-1/
  );
  await expect(page.locator('app-message-list')).toContainText('Release checklist');
});

for (const status of [403, 500]) {
  test(`shows ${status} errors separately from empty tasks and retries`, async ({ page }) => {
    const api = await mockTasks(page);
    api.fail(status);
    await page.goto(tasksUrl);
    await expect(page.getByRole('alert')).toContainText('No se pueden cargar las tareas');
    await expect(page.getByText('No se encontraron tareas')).toHaveCount(0);
    api.fail(0);
    api.setEmpty();
    await page.getByRole('button', { name: 'Reintentar' }).click();
    await expect(page.getByText('No se encontraron tareas')).toBeVisible();
    await expect(page.getByRole('alert')).toHaveCount(0);
    await page.getByRole('button', { name: 'Volver al chat' }).click();
    await expect(page.locator('app-chat-header')).toContainText('release-planning');
  });
}

test('switching workspace clears channel context and survives reload', async ({ page }) => {
  const api = await mockTasks(page);
  await page.goto(tasksUrl);
  await expect(page.getByRole('table')).toContainText('SYN-101');
  await page
    .locator('app-task-filter-sidebar')
    .getByRole('button', { name: /Engineering/ })
    .click();
  await page.getByRole('option', { name: /Design/ }).click();
  await expect(page).toHaveURL(/\/tasks\?workspaceId=workspace-2$/);
  await expect(page.getByRole('table')).toContainText('SYN-201');
  await expect(page.getByRole('table')).not.toContainText('SYN-101');
  expect(api.requests.at(-1)).toEqual({
    workspaceId: 'workspace-2',
    channelId: null,
    header: 'workspace-2',
  });
  await page.reload();
  await expect(page.getByRole('table')).toContainText('SYN-201');
  await expect(page.getByRole('button', { name: 'Volver al chat' })).toHaveCount(0);
});

test('unknown workspace never falls back to another workspace tasks', async ({ page }) => {
  const api = await mockTasks(page);
  await page.goto('/tasks?workspaceId=unavailable&channelId=channel-1&fromChat=true');
  await expect(page.getByRole('alert')).toContainText('No tienes acceso a este workspace');
  await expect(page.getByRole('table')).toHaveCount(0);
  expect(api.requests).toEqual([]);
});

test('direct chat opens workspace tasks and can return to the direct conversation', async ({
  page,
}) => {
  const api = await mockTasks(page);
  await page.goto('/messages?workspaceId=workspace-1&conversationId=direct-1');
  await page
    .locator('app-chat-header')
    .getByRole('button', { name: 'Tareas', exact: true })
    .click();
  await expect(page).toHaveURL(
    /\/tasks\?workspaceId=workspace-1&conversationId=direct-1&fromChat=true/
  );
  await expect(page.getByRole('table')).toContainText('SYN-103');
  expect(api.requests.at(-1)?.channelId).toBeNull();
  await page.reload();
  await page.getByRole('button', { name: 'Volver al chat' }).click();
  await expect(page).toHaveURL(/\/messages\?workspaceId=workspace-1&conversationId=direct-1/);
  await expect(page.locator('app-chat-header')).toContainText('Grace');
});
