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
  '/workspace/join/invite-code',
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
      const tableContainer = page.locator(
        '.ws-list__table-container, .channels-main__table-container, .tasks-main__table-container'
      );
      if (await tableContainer.count()) {
        const headers = await tableContainer
          .locator('th')
          .evaluateAll(elements => elements.map(el => el.getBoundingClientRect().width));
        expect(
          headers.every(width => width >= 64),
          `${route}: columns remain legible`
        ).toBe(true);
        if (width <= 768 && (width < 640 || route !== '/workspace/list')) {
          expect(await tableContainer.evaluate(el => el.scrollWidth > el.clientWidth)).toBe(true);
          await tableContainer.evaluate(el => (el.scrollLeft = el.scrollWidth));
          expect(await tableContainer.evaluate(el => el.scrollLeft)).toBeGreaterThan(0);
          await tableContainer.evaluate(el => (el.scrollLeft = 0));
        }
      }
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
            animations: 'disabled',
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
      if (route === '/files') await expect(page.locator('app-file-card')).toHaveCount(1);
      const name = route.split('?')[0].replaceAll('/', '-');
      await page.screenshot({
        animations: 'disabled',
        path: testInfo.outputPath(`${width}${name}.png`),
        fullPage: true,
      });
      const sizes = await page.evaluate(() => ({
        width: innerWidth,
        content: document.documentElement.scrollWidth,
      }));
      expect.soft(sizes.content, route).toBeLessThanOrEqual(sizes.width);
      for (const element of await page
        .locator('main > app-user-header, app-chat-header, .files__header, .notifications__filters')
        .all()) {
        expect
          .soft(
            await element.evaluate(el => el.scrollWidth <= el.clientWidth + 1),
            `${route}: internal overflow`
          )
          .toBe(true);
      }
      if (route === '/workspace/join/invite-code') {
        const copy = page.locator('.join-page__workspace-copy');
        const join = page.locator('.join-page__join-button');
        await expect(copy).toContainText('Engineering');
        expect(await copy.evaluate(el => el.scrollWidth <= el.clientWidth + 1)).toBe(true);
        const textBox = (await copy.boundingBox())!;
        const buttonBox = (await join.boundingBox())!;
        expect(
          buttonBox.y >= textBox.y + textBox.height - 1 ||
            buttonBox.x >= textBox.x + textBox.width - 1
        ).toBe(true);
      }
      if (route === '/auth/login') {
        await page.getByRole('tab', { name: 'Registrarse', exact: true }).click();
        await page.screenshot({
          animations: 'disabled',
          path: testInfo.outputPath(`${width}-register.png`),
          fullPage: true,
        });
        expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(width);
      }
      if (route === '/profile') {
        await page.getByRole('button', { name: 'Editar', exact: true }).click();
        await withinViewport(page.locator('.profile__form'));
        await page.screenshot({
          animations: 'disabled',
          path: testInfo.outputPath(`${width}-profile-edit.png`),
          fullPage: true,
        });
      }
      if (route === '/files') {
        await page.getByRole('button', { name: /^Abrir release-planning/ }).click();
        await withinViewport(page.locator('app-file-detail-panel'));
        await page.screenshot({
          animations: 'disabled',
          path: testInfo.outputPath(`${width}-file-detail.png`),
        });
        await page.getByRole('button', { name: 'Cerrar detalle' }).click();
        await expect(page.locator('app-file-detail-panel')).toHaveCount(0);
        await page.getByRole('button', { name: 'Vista en lista' }).click();
        await expect(page.getByRole('table')).toContainText('release-planning');
        await page.screenshot({
          animations: 'disabled',
          path: testInfo.outputPath(`${width}-file-table.png`),
        });
      }
      if (route.startsWith('/messages')) {
        const message = page.locator('app-message-item').first();
        await message.hover();
        await message.getByRole('button', { name: 'Responder en hilo' }).click();
        await withinViewport(page.locator('.syn-thread'));
        await expect(page.locator('app-thread-panel')).toContainText('Release checklist');
        await page.screenshot({
          animations: 'disabled',
          path: testInfo.outputPath(`${width}-thread.png`),
        });
        await page.getByRole('button', { name: 'Cerrar hilo' }).click();
        await page.getByRole('button', { name: 'Fijados (0)' }).click();
        await withinViewport(page.locator('dialog.pins'));
        await page.screenshot({
          animations: 'disabled',
          path: testInfo.outputPath(`${width}-pins.png`),
        });
        await page.getByRole('button', { name: 'Cerrar fijados' }).click();
      }
    }
  });
}

async function withinViewport(locator: Locator) {
  const viewport = locator.page().viewportSize()!;
  await expect
    .poll(
      async () => {
        const box = await locator.boundingBox();
        return (
          !!box &&
          box.x >= 0 &&
          box.y >= 0 &&
          box.x + box.width <= viewport.width + 1 &&
          box.y + box.height <= viewport.height + 1
        );
      },
      { message: `${locator}: fits after its opening animation` }
    )
    .toBe(true);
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
    await page.screenshot({
      animations: 'disabled',
      path: testInfo.outputPath(`${width}-workspace-modal.png`),
    });
    await dialog.getByRole('button', { name: 'Cerrar', exact: true }).click();
    await expect(dialog).toHaveCount(0);
  });
}

for (const width of [360, 390, 768, 1440]) {
  test(`channel, task and settings dialogs fit at ${width}px`, async ({ page }, testInfo) => {
    await page.setViewportSize({ width, height: 600 });
    await mockResponsiveApi(page);
    for (const [route, action] of [
      ['/channels/manage', 'Crear canal'],
      ['/tasks?workspaceId=workspace-1&channelId=channel-1&fromChat=true', 'Nueva tarea'],
      ['/settings', 'Cerrar sesión'],
    ]) {
      await page.goto(route);
      const trigger = page.locator('main').getByRole('button', { name: action, exact: true });
      await expect(trigger).toBeEnabled();
      await trigger.click();
      const dialog = page.getByRole('dialog');
      await expect(dialog).toBeVisible();
      await withinViewport(dialog);
      await page.screenshot({
        animations: 'disabled',
        path: testInfo.outputPath(`${width}-${action.replaceAll(' ', '-')}.png`),
      });
      const close = dialog.getByRole('button', { name: /^(Cerrar|Cancelar)$/ }).first();
      await close.click();
      await expect(dialog).not.toBeVisible();
    }
  });
}
