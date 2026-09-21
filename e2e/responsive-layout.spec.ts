import { expect, Locator, test } from '@playwright/test';
import { mockResponsiveApi } from './helpers/responsive-api';

const routes = [
  '/auth/login',
  '/auth/verify-email',
  '/auth/forgot-password',
  '/auth/change-password',
  '/welcome',
  '/workspace/list',
  '/workspace/create',
  '/workspace/select',
  '/workspace/join',
  '/messages?workspaceId=workspace-1&channelId=channel-1',
  '/channels/manage',
  '/tasks',
  '/files',
  '/profile',
  '/settings',
  '/settings/notifications',
  '/notifications',
];
for (const width of [360, 390, 768, 1440]) {
  test(`screens fit at ${width}px`, async ({ page }, testInfo) => {
    await page.setViewportSize({ width, height: 900 });
    await mockResponsiveApi(page);
    for (const route of routes) {
      await page.goto(route);
      await page.locator('app-root').waitFor();
      await expect(page.locator('app-root > :not(router-outlet)')).toBeVisible();
      if (route.startsWith('/messages')) {
        await expect(page.locator('app-message-list')).toContainText('Release checklist');
      }
      if (route === '/tasks') await expect(page.getByRole('table')).toContainText('SYN-201');
      if (route === '/channels/manage')
        await expect(page.getByRole('table')).toContainText('release-planning');
      if (route === '/workspace/list')
        await expect(page.getByRole('table')).toContainText('Engineering');
      const sidebar = page.locator('app-responsive-sidebar');
      if (await sidebar.count()) {
        const toggle = sidebar.getByRole('button', { name: 'Abrir menú', exact: true });
        if (width <= 768) {
          await expect(toggle).toBeVisible();
          await expect(toggle.locator('svg path')).toHaveAttribute('d', /M4/);
          const logo = await page.locator('.rail__brand').boundingBox();
          const menu = await toggle.boundingBox();
          expect(menu!.x).toBeGreaterThanOrEqual(logo!.x + logo!.width);
          await toggle.click();
          await expect(sidebar.locator('.sidebar-panel')).toBeVisible();
          await withinViewport(sidebar.locator('.sidebar-panel'));
          await page.screenshot({
            path: testInfo.outputPath(
              `${width}-${route.split('?')[0].replaceAll('/', '-')}-menu.png`
            ),
          });
          await page.keyboard.press('Escape');
          await expect(sidebar.locator('.sidebar-panel')).toBeHidden();
          await expect(toggle).toBeFocused();
          await toggle.click();
          await sidebar
            .getByRole('button', { name: 'Cerrar menú lateral' })
            .click({ position: { x: width - 57 - 2, y: 200 } });
          await expect(sidebar.locator('.sidebar-panel')).toBeHidden();
        } else {
          await expect(toggle).toBeHidden();
          await expect(sidebar.locator('.sidebar-panel')).toBeVisible();
        }
      }
      const bell = page.locator('app-user-header summary');
      if (await bell.count()) {
        await bell.click();
        await withinViewport(page.locator('.user-header__panel'));
        await bell.click();
      }
      const name = route.split('?')[0].replaceAll('/', '-');
      await page.screenshot({ path: testInfo.outputPath(`${width}${name}.png`), fullPage: true });
      const sizes = await page.evaluate(() => ({
        width: innerWidth,
        content: document.documentElement.scrollWidth,
      }));
      expect.soft(sizes.content, route).toBeLessThanOrEqual(sizes.width);
    }
  });
}

async function withinViewport(locator: Locator) {
  const box = await locator.boundingBox();
  const viewport = locator.page().viewportSize()!;
  expect(box).not.toBeNull();
  expect(box!.x).toBeGreaterThanOrEqual(0);
  expect(box!.y).toBeGreaterThanOrEqual(0);
  expect(box!.x + box!.width).toBeLessThanOrEqual(viewport.width + 1);
  expect(box!.y + box!.height).toBeLessThanOrEqual(viewport.height + 1);
}

for (const width of [360, 390, 768, 1440]) {
  test(`workspace modal remains usable at ${width}px and short heights`, async ({
    page,
  }, testInfo) => {
    await page.setViewportSize({ width, height: 480 });
    await mockResponsiveApi(page);
    await page.goto('/workspace/list');
    await expect(page.getByRole('table')).toContainText('Engineering');
    await page.locator('main').getByRole('button', { name: 'Crear workspace' }).click();
    const dialog = page.getByRole('dialog');
    await expect(dialog).toBeVisible();
    await withinViewport(dialog);
    await page.screenshot({ path: testInfo.outputPath(`${width}-workspace-modal.png`) });
    await dialog.getByRole('button', { name: 'Cerrar', exact: true }).click();
    await expect(dialog).toHaveCount(0);
  });
}
