import { expect, test } from '@playwright/test';

for (const savedId of [null, 'deleted-workspace', 'workspace-2']) {
  test(`selects a valid workspace on entry and reload (${savedId ?? 'no preference'})`, async ({
    page,
  }) => {
    const workspaces = [
      { id: 'workspace-1', name: 'Engineering', role: 'OWNER' },
      { id: 'workspace-2', name: 'Design', role: 'OWNER' },
    ];
    const selected = workspaces[savedId === 'workspace-2' ? 1 : 0];
    const errors: string[] = [];
    page.on('pageerror', error => errors.push(error.message));
    await page.addInitScript(id => {
      localStorage.setItem('auth_token', 'browser-test-token');
      if (!sessionStorage.getItem('workspace-test-initialized')) {
        if (id) localStorage.setItem('selected_workspace_id', JSON.stringify(id));
        else localStorage.removeItem('selected_workspace_id');
        sessionStorage.setItem('workspace-test-initialized', 'true');
      }
    }, savedId);
    await page.route('**/api/v1/**', async route => {
      const path = new URL(route.request().url()).pathname;
      if (path === '/api/v1/users/me')
        return route.fulfill({
          json: { id: 'user-1', name: 'Ada', username: 'ada', email: 'ada@example.test' },
        });
      if (path === '/api/v1/workspaces') return route.fulfill({ json: workspaces });
      if (path.includes('/notifications'))
        return route.fulfill({ json: { content: [], totalElements: 0, last: true } });
      return route.fulfill({ json: [] });
    });
    await page.goto('/messages');
    await expect(page).toHaveURL(/\/messages/);
    const name = page.locator('.sidebar__workspace-name');
    await expect(name).toHaveText(selected.name);
    await expect
      .poll(() => page.evaluate(() => JSON.parse(localStorage.getItem('selected_workspace_id')!)))
      .toBe(selected.id);
    await page.reload();
    await expect(name).toHaveText(selected.name);
    expect(errors).toEqual([]);
  });
}
