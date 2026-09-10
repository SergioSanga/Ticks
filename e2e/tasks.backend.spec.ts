import { randomUUID } from 'node:crypto';
import { expect, test } from '@playwright/test';

test.skip(process.env.E2E_REAL_BACKEND !== 'true', 'Requires the local backend and MailHog');

test('creates, edits, reloads and deletes a task through the browser', async ({
  page,
  request,
}, testInfo) => {
  test.setTimeout(90000);
  const id = randomUUID().replace(/-/g, '').slice(0, 10);
  const email = `tasks-e2e-${id}@example.test`;
  const password = 'SecurePassword123!';
  const registration = await request.post('/api/v1/auth/register', {
    data: { name: 'Task Browser Test', username: `tasks_${id}`, email, password },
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
    data: { name: `Task browser ${id}` },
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
  await page.goto('/tasks');
  await page.getByRole('button', { name: 'Nueva tarea', exact: true }).last().click();
  const dialog = page.getByRole('dialog', { name: 'Nueva tarea' });
  await dialog.getByLabel('Codigo', { exact: true }).fill(`UI-${id}`);
  await dialog.getByLabel('Titulo', { exact: true }).fill(`Browser task ${id}`);
  const created = page.waitForResponse(
    r => r.request().method() === 'POST' && r.url().endsWith('/tasks')
  );
  await dialog.getByRole('button', { name: 'Crear tarea', exact: true }).click();
  expect((await created).status()).toBe(201);
  await page.reload();
  const row = page.getByRole('row').filter({ hasText: `UI-${id}` });
  await expect(row).toContainText(`Browser task ${id}`);
  await row.getByRole('button', { name: 'Editar tarea', exact: true }).click();
  const edit = page.getByRole('dialog', { name: 'Editar tarea' });
  await edit.getByLabel('Titulo', { exact: true }).fill(`Updated task ${id}`);
  const updated = page.waitForResponse(
    r => r.request().method() === 'PATCH' && r.url().includes('/tasks/')
  );
  await edit.getByRole('button', { name: 'Guardar cambios', exact: true }).click();
  expect((await updated).status()).toBe(200);
  await page.reload();
  await expect(row).toContainText(`Updated task ${id}`);
  await row.getByRole('button', { name: 'Ver tarea', exact: true }).click();
  await expect(page.getByRole('dialog', { name: 'Detalle de tarea' })).toBeInViewport({ ratio: 1 });
  await page.screenshot({
    path: testInfo.outputPath('task-detail.png'),
    fullPage: true,
    animations: 'disabled',
  });
  await page
    .locator('app-task-detail-aside')
    .getByRole('button', { name: 'Cerrar', exact: true })
    .first()
    .click();
  await row.getByRole('button', { name: 'Eliminar tarea', exact: true }).click();
  const deleted = page.waitForResponse(
    r => r.request().method() === 'DELETE' && r.url().includes('/tasks/')
  );
  await page
    .getByRole('dialog', { name: 'Eliminar tarea' })
    .getByRole('button', { name: 'Eliminar', exact: true })
    .click();
  expect((await deleted).status()).toBe(204);
  await page.reload();
  await expect(row).toHaveCount(0);
});
