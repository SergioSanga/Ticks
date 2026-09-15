import { expect, Page, test } from '@playwright/test';

async function mockChannel(page: Page, canManage: boolean, initiallyPinned = false) {
  let pinned = initiallyPinned;
  let rejectPin = false;
  const user = { id: 'user-1', name: 'Ada', username: 'ada', email: 'ada@example.test' };
  const workspace = {
    id: 'workspace-1',
    name: 'Pin Workspace',
    role: canManage ? 'OWNER' : 'MEMBER',
  };
  const message = () => ({
    id: 'message-1',
    conversationId: 'channel-1',
    workspaceId: workspace.id,
    userId: user.id,
    parentId: null,
    content: 'Important release announcement with details for the entire channel.',
    messageType: 'TEXT',
    createdAt: '2026-09-14T10:00:00',
    updatedAt: '2026-09-14T10:00:00',
    pinned,
    contentDeleted: false,
    edited: false,
    files: [],
    replyCount: 0,
  });
  await page.addInitScript(() => {
    localStorage.setItem('auth_token', 'browser-test-token');
    localStorage.setItem('selected_workspace_id', JSON.stringify('workspace-1'));
  });
  await page.route('**/api/v1/**', async route => {
    const path = new URL(route.request().url()).pathname;
    if (path === '/api/v1/users/me') return route.fulfill({ json: user });
    if (path === '/api/v1/workspaces') return route.fulfill({ json: [workspace] });
    if (path.endsWith('/members'))
      return route.fulfill({
        json: [
          {
            id: 'member-1',
            userId: user.id,
            name: user.name,
            username: user.username,
            role: canManage ? 'OWNER' : 'MEMBER',
            roleName: canManage ? 'OWNER' : 'MEMBER',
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
            createdAt: '2026-09-01T10:00:00',
            updatedAt: '2026-09-01T10:00:00',
          },
        ],
      });
    if (path === '/api/v1/conversations/channel-1/messages')
      return route.fulfill({ json: [message()] });
    if (path === '/api/v1/channels/channel-1/pins')
      return route.fulfill({
        json: {
          messages: pinned ? [message()] : [],
          totalCount: pinned ? 1 : 0,
          hasMore: false,
          canManage,
        },
      });
    if (path === '/api/v1/messages/message-1/pin') {
      if (!canManage || rejectPin)
        return route.fulfill({
          status: 403,
          json: { message: 'No tienes permiso para fijar mensajes.' },
        });
      pinned = route.request().method() === 'POST';
      return route.fulfill({ json: message() });
    }
    if (path.includes('/notifications'))
      return route.fulfill({ json: { content: [], totalElements: 0, last: true } });
    return route.fulfill({ json: [] });
  });
  return {
    rejectNextPin: () => {
      rejectPin = true;
    },
  };
}

test('pins, persists after reload, opens the section and unpins without opening a thread', async ({
  page,
}, testInfo) => {
  await mockChannel(page, true);
  await page.goto('/messages?channelId=channel-1');
  await expect(page.getByRole('button', { name: 'Fijados (0)', exact: true })).toBeVisible();
  const item = page.locator('app-message-item').first();
  await item.hover();
  await item.getByRole('button', { name: 'Fijar mensaje', exact: true }).click();
  await expect(page.getByRole('button', { name: 'Fijados (1)', exact: true })).toBeVisible();
  await expect(page.locator('app-thread-panel')).toHaveCount(0);
  await page.reload();
  await page.getByRole('button', { name: 'Fijados (1)', exact: true }).click();
  const panel = page.getByRole('dialog', { name: 'Mensajes fijados 1' });
  await expect(panel).toBeVisible();
  await expect(panel).toContainText('Important release announcement');
  const bounds = await panel.boundingBox();
  expect(bounds!.x).toBeGreaterThanOrEqual(0);
  expect(bounds!.x + bounds!.width).toBeLessThanOrEqual(page.viewportSize()!.width + 1);
  expect(await panel.evaluate(element => element.scrollWidth <= element.clientWidth)).toBe(true);
  await page.screenshot({ path: testInfo.outputPath('pinned-messages.png'), fullPage: true });
  await panel.getByRole('button', { name: 'Ver mensaje', exact: true }).click();
  await expect(panel).toHaveCount(0);
  await expect(page.locator('app-thread-panel')).toHaveCount(0);
  await page.getByRole('button', { name: 'Fijados (1)', exact: true }).click();
  await page
    .getByRole('dialog')
    .getByRole('button', { name: 'Desfijar mensaje', exact: true })
    .click();
  await expect(page.getByRole('dialog')).toContainText('No hay mensajes fijados');
  await page.getByRole('button', { name: 'Cerrar fijados', exact: true }).click();
  await expect(page.getByRole('button', { name: 'Fijados (0)', exact: true })).toBeVisible();
});

test('ordinary members see persisted pins without pin or unpin actions', async ({ page }) => {
  await mockChannel(page, false, true);
  await page.goto('/messages?channelId=channel-1');
  await page.getByRole('button', { name: 'Fijados (1)', exact: true }).click();
  await expect(page.getByRole('dialog')).toContainText('Important release announcement');
  await expect(page.getByRole('button', { name: 'Desfijar mensaje', exact: true })).toHaveCount(0);
  await page.keyboard.press('Escape');
  await expect(page.getByRole('dialog')).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'Fijar mensaje', exact: true })).toHaveCount(0);
});

test('shows permission errors without changing the count or opening a thread', async ({ page }) => {
  const api = await mockChannel(page, true);
  await page.goto('/messages?channelId=channel-1');
  await expect(page.getByRole('button', { name: 'Fijados (0)', exact: true })).toBeVisible();
  api.rejectNextPin();
  const item = page.locator('app-message-item').first();
  await item.hover();
  await item.getByRole('button', { name: 'Fijar mensaje', exact: true }).click();
  await expect(page.getByRole('alert')).toContainText('No tienes permiso');
  await expect(page.getByRole('button', { name: 'Fijados (0)', exact: true })).toBeVisible();
  await expect(page.locator('app-thread-panel')).toHaveCount(0);
});
