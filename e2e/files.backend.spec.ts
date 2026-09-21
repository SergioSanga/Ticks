import { readFile } from 'node:fs/promises';
import { randomUUID } from 'node:crypto';
import { expect, test } from '@playwright/test';

test.skip(process.env.E2E_REAL_BACKEND !== 'true', 'Requires the local backend and MailHog');

test('uploads, lists, downloads and deletes files through the browser', async ({
  page,
  request,
}, testInfo) => {
  test.setTimeout(90000);
  const id = randomUUID().replace(/-/g, '').slice(0, 10);
  const email = `files-e2e-${id}@example.test`;
  const password = 'SecurePassword123!';
  const registration = await request.post('/api/v1/auth/register', {
    data: { name: 'File Browser Test', username: `files_${id}`, email, password },
  });
  expect(registration.status()).toBe(201);
  let token = '';
  await expect
    .poll(
      async () => {
        const response = await request.get(
          `http://127.0.0.1:8025/api/v2/search?kind=to&query=${email}`
        );
        expect(response.ok()).toBe(true);
        const inbox = await response.json();
        for (const message of inbox.items) {
          const body = message.Content.Body.replace(/=\r?\n/g, '').replace(/=3D/g, '=');
          token = body.match(/token=([A-Za-z0-9_.-]+)/)?.[1] ?? '';
          if (token) return true;
        }
        return false;
      },
      { timeout: 15000 }
    )
    .toBe(true);
  expect((await request.post('/api/v1/auth/verify-email', { data: { token } })).status()).toBe(200);
  const login = await request.post('/api/v1/auth/login', { data: { email, password } });
  expect(login.status()).toBe(200);
  const session = await login.json();
  const createdWorkspace = await request.post('/api/v1/workspaces', {
    headers: { Authorization: `Bearer ${session.accessToken}` },
    data: { name: `File browser ${id}` },
  });
  expect(createdWorkspace.status()).toBe(201);
  const workspace = await createdWorkspace.json();
  await page.addInitScript(
    ({ session, workspaceId }) => {
      localStorage.setItem('auth_token', session.accessToken);
      localStorage.setItem('refresh_token', session.refreshToken);
      localStorage.setItem('selected_workspace_id', JSON.stringify(workspaceId));
    },
    { session, workspaceId: workspace.id }
  );
  const initialLoad = page.waitForResponse(r =>
    r.url().includes(`/files/workspace/${workspace.id}`)
  );
  await page.goto('/files');
  expect((await initialLoad).status()).toBe(200);
  const name = `browser-${id}.txt`;
  const content = Buffer.from('File upload regression test.\n'.repeat(40000));
  const uploaded = page.waitForResponse(
    r => r.request().method() === 'POST' && r.url().includes('/files/upload')
  );
  await page
    .locator('input[type="file"]')
    .setInputFiles({ name, mimeType: 'text/plain', buffer: content });
  expect((await uploaded).status()).toBe(201);
  const card = page.locator('app-file-card').filter({ hasText: name });
  await expect(card).toBeVisible();
  await page.reload();
  await expect(card).toBeVisible();
  await page.getByRole('button', { name: 'Vista en lista' }).click();
  const row = page.getByRole('row').filter({ hasText: name });
  await expect(row).toBeVisible();
  await page.getByRole('button', { name: 'Vista en grilla' }).click();
  await card.click();
  const detail = page.locator('app-file-detail-panel');
  await expect(detail.getByRole('heading', { name })).toBeVisible();
  await page.screenshot({
    path: testInfo.outputPath('file-detail.png'),
    fullPage: true,
    animations: 'disabled',
  });
  const downloaded = page.waitForEvent('download');
  await detail.getByRole('button', { name: 'Descargar', exact: true }).click();
  const download = await downloaded;
  expect(await download.failure()).toBeNull();
  expect(download.suggestedFilename()).toBe(name);
  expect(await readFile((await download.path())!)).toEqual(content);
  const removed = page.waitForResponse(
    r => r.request().method() === 'DELETE' && r.url().includes('/files/')
  );
  await detail.getByRole('button', { name: 'Eliminar', exact: true }).click();
  expect((await removed).status()).toBe(204);
  await page.reload();
  await expect(card).toHaveCount(0);
});
