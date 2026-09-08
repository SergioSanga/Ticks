import { expect, test } from '@playwright/test';

test('Google SDK failure keeps email login available', async ({ page }, testInfo) => {
  await page.route('https://accounts.google.com/**', route => route.abort());
  await page.goto('/auth/login');
  await expect(page.getByRole('status')).toContainText('Google no está disponible');
  await expect(page.locator('#login-email')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Iniciar sesión', exact: true })).toBeEnabled();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
  await page.screenshot({
    path: testInfo.outputPath('login-google-unavailable.png'),
    fullPage: true,
  });
});

test('Google credential reaches the backend and errors are displayed', async ({
  page,
}, testInfo) => {
  await page.route('https://accounts.google.com/gsi/client', route =>
    route.fulfill({
      contentType: 'application/javascript',
      body: `let config;
      window.google = { accounts: { id: {
        initialize: value => { config = value; },
        renderButton: (element, options) => {
          const button = document.createElement('button');
          button.textContent = 'Continuar con Google';
          button.style.width = options.width + 'px';
          button.onclick = () => config.callback({ credential: 'google-test-credential' });
          element.appendChild(button);
        }
      } } };`,
    })
  );
  await page.route('**/auth/oauth2/google', async route => {
    expect(route.request().postDataJSON()).toEqual({ token: 'google-test-credential' });
    await route.fulfill({ status: 401, json: { message: 'Credencial de Google inválida' } });
  });
  await page.goto('/auth/login');
  const button = page.getByRole('button', { name: 'Continuar con Google' });
  await expect(button).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
  await page.screenshot({ path: testInfo.outputPath('login-google-button.png'), fullPage: true });
  await button.click();
  await expect(page.getByRole('alert')).toContainText('Credencial de Google inválida');
  await expect(page).toHaveURL(/\/auth\/login$/);
  expect(await page.evaluate(() => localStorage.getItem('auth_token'))).toBeNull();
});
