import { expect, test } from '@playwright/test';
import { readFileSync } from 'node:fs';

const image = `data:image/png;base64,${readFileSync('public/assets/images/logo/ticks-logo.png').toString('base64')}`;

test('loads link previews independently and preserves individual controls on reload', async ({
  page,
}, testInfo) => {
  const user = { id: 'user-1', name: 'Ada', username: 'ada', email: 'ada@example.test' };
  const workspace = { id: 'workspace-1', name: 'Engineering', role: 'OWNER' };
  const channel = {
    id: 'channel-1',
    name: 'general',
    visibility: 'PUBLIC',
    createdBy: user.id,
    createdAt: '2026-09-01T12:00:00',
    updatedAt: '2026-09-01T12:00:00',
  };
  const message = {
    id: 'message-1',
    conversationId: channel.id,
    workspaceId: workspace.id,
    userId: user.id,
    content: 'Review https://example.com/product and http://127.0.0.1/private',
    messageType: 'TEXT',
    createdAt: '2026-09-14T12:00:00',
    updatedAt: '2026-09-14T12:00:00',
    files: [],
    replyCount: 0,
  };
  let release: () => void = () => {};
  const gate = new Promise<void>(resolve => {
    release = resolve;
  });
  const errors: string[] = [];
  page.on('pageerror', error => errors.push(error.message));
  await page.addInitScript(() => {
    localStorage.setItem('auth_token', 'browser-test-token');
    localStorage.setItem('selected_workspace_id', JSON.stringify('workspace-1'));
  });
  await page.route('**/api/v1/**', async route => {
    const path = new URL(route.request().url()).pathname;
    if (path === '/api/v1/users/me') return route.fulfill({ json: user });
    if (path === '/api/v1/workspaces') return route.fulfill({ json: [workspace] });
    if (path.endsWith('/members'))
      return route.fulfill({ json: [{ userId: user.id, name: user.name, role: 'OWNER' }] });
    if (path === '/api/v1/channels') return route.fulfill({ json: [channel] });
    if (path.endsWith('/link-previews')) {
      await gate;
      return route.fulfill({
        json: [
          {
            url: 'https://example.com/product',
            title: 'Ticks: shared links for your team',
            description: 'Product updates, decisions and resources shared in one conversation.',
            image,
          },
        ],
      });
    }
    if (path === '/api/v1/conversations/channel-1/messages')
      return route.fulfill({ json: [message] });
    if (path.endsWith('/replies')) return route.fulfill({ json: [] });
    if (path.endsWith('/follow')) return route.fulfill({ json: { following: false } });
    if (path.includes('/notifications'))
      return route.fulfill({ json: { content: [], totalElements: 0, last: true } });
    return route.fulfill({ json: [] });
  });

  await page.goto('/messages?channelId=channel-1');
  const item = page.locator('app-message-item').first();
  await expect(
    item.getByRole('link', { name: 'https://example.com/product', exact: true })
  ).toBeVisible();
  await expect(item.locator('article.preview')).toHaveCount(0);
  release();
  await expect(item.locator('.preview__title')).toHaveText('Ticks: shared links for your team');
  await expect(
    item.getByRole('link', { name: 'http://127.0.0.1/private', exact: true })
  ).toBeVisible();
  await expect(item.locator('article.preview')).toHaveCount(1);
  await expect
    .poll(() =>
      item.locator('.preview__image').evaluate((element: HTMLImageElement) => element.naturalWidth)
    )
    .toBeGreaterThan(0);
  await page.screenshot({ path: testInfo.outputPath('link-preview.png'), fullPage: true });
  const bounds = await item.locator('article.preview').boundingBox();
  expect(bounds!.x).toBeGreaterThanOrEqual(0);
  expect(bounds!.x + bounds!.width).toBeLessThanOrEqual(page.viewportSize()!.width);
  expect(
    await item
      .locator('article.preview')
      .evaluate(element => element.scrollWidth <= element.clientWidth)
  ).toBe(true);

  await item.getByRole('button', { name: 'Contraer vista previa' }).click();
  await expect(item.locator('.preview__link')).toHaveCount(0);
  await expect(page.locator('app-thread-panel')).toHaveCount(0);
  await page.reload();
  await expect(item.getByRole('button', { name: 'Expandir vista previa' })).toBeVisible();
  await item.getByRole('button', { name: 'Ocultar vista previa' }).click();
  await page.reload();
  await expect(
    item.getByRole('button', { name: 'Mostrar vista previa de example.com' })
  ).toBeVisible();
  await expect(item.locator('article.preview')).toHaveCount(0);
  await item.getByRole('button', { name: 'Mostrar vista previa de example.com' }).click();
  await expect(item.locator('.preview__title')).toBeVisible();
  await item.getByRole('button', { name: 'Responder en hilo' }).click();
  await expect(page.locator('app-thread-panel .preview__title')).toBeVisible();
  expect(errors).toEqual([]);
});
