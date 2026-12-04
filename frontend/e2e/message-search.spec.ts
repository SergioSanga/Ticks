import { expect, test } from '@playwright/test';

test('combines search filters, restores them on reload and clears them', async ({
  page,
}, testInfo) => {
  const user = {
    id: 'user-1',
    name: 'Search Tester',
    username: 'search_tester',
    email: 'search@example.test',
  };
  const workspace = { id: 'workspace-1', name: 'Search Workspace', role: 'OWNER' };
  const channels = ['general', 'engineering'].map((name, index) => ({
    id: `channel-${index}`,
    name,
    visibility: 'PUBLIC',
    createdBy: user.id,
    createdAt: '2026-09-01T12:00:00',
    updatedAt: '2026-09-01T12:00:00',
  }));
  const searches: URL[] = [];
  await page.addInitScript(() => {
    localStorage.setItem('auth_token', 'browser-test-token');
    localStorage.setItem('selected_workspace_id', JSON.stringify('workspace-1'));
  });
  await page.route('**/api/v1/**', async route => {
    const url = new URL(route.request().url());
    const path = url.pathname;
    if (path === '/api/v1/users/me') return route.fulfill({ json: user });
    if (path === '/api/v1/workspaces') return route.fulfill({ json: [workspace] });
    if (path.endsWith('/members'))
      return route.fulfill({ json: [{ userId: user.id, name: user.name, role: 'OWNER' }] });
    if (path === '/api/v1/channels') return route.fulfill({ json: channels });
    if (path === '/api/v1/messages/search') {
      searches.push(url);
      return route.fulfill({
        json: {
          content: [
            {
              id: 'message-1',
              conversationId: url.searchParams.get('channel') || 'channel-1',
              workspaceId: workspace.id,
              userId: user.id,
              content: 'hello search result',
              messageType: 'TEXT',
              createdAt: '2026-09-10T23:59:59',
              updatedAt: '2026-09-10T23:59:59',
              files: [],
              replyCount: 0,
            },
          ],
          totalElements: 1,
          last: true,
        },
      });
    }
    if (path.includes('/notifications'))
      return route.fulfill({ json: { content: [], totalElements: 0, last: true } });
    return route.fulfill({ json: [] });
  });
  await page.goto('/messages?q=hello');
  const panel = page.locator('app-message-search');
  await expect(panel.getByRole('combobox', { name: 'Canal' })).toBeVisible();
  await panel.getByRole('combobox', { name: 'Canal' }).selectOption('channel-1');
  await panel.getByLabel('Desde').fill('2026-09-01');
  await panel.getByLabel('Hasta').fill('2026-09-10');
  await expect.poll(() => searches.at(-1)?.searchParams.get('to')).toBe('2026-09-10');
  const params = searches.at(-1)!.searchParams;
  expect(params.get('channel')).toBe('channel-1');
  expect(params.get('from')).toBe('2026-09-01');
  await expect(page).toHaveURL(/to=2026-09-10/);
  await page.reload();
  await expect(panel.getByRole('combobox', { name: 'Canal' })).toHaveValue('channel-1');
  await expect(panel.getByLabel('Desde')).toHaveValue('2026-09-01');
  await expect(panel.getByLabel('Hasta')).toHaveValue('2026-09-10');
  await expect(panel.locator('.message-search__results')).toContainText('hello search result');
  await page.screenshot({ path: testInfo.outputPath('search-filters.png'), fullPage: true });
  const bounds = await panel.boundingBox();
  expect(bounds!.x).toBeGreaterThanOrEqual(0);
  expect(bounds!.x + bounds!.width).toBeLessThanOrEqual(page.viewportSize()!.width);
  expect(await panel.evaluate(element => element.scrollWidth <= element.clientWidth)).toBe(true);
  await panel.getByRole('button', { name: 'Limpiar', exact: true }).click();
  await expect(page).toHaveURL(/\/messages$/);
  await expect(panel.getByLabel('Desde')).toHaveValue('');
  await expect(panel.getByRole('combobox', { name: 'Canal' })).toHaveValue('');
  await panel.getByRole('button', { name: 'Cerrar búsqueda' }).click();
  await expect(panel).toHaveCount(0);
});
