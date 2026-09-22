import { expect, test, Page } from '@playwright/test';

async function mockGoogle(page: Page): Promise<void> {
  await page.route('https://accounts.google.com/gsi/client', route =>
    route.fulfill({
      contentType: 'application/javascript',
      body: `let config;
      window.google = { accounts: { id: {
        initialize: value => { config = value; },
        renderButton: (element, options) => {
          const button = document.createElement('button');
          button.textContent = options.text === 'signup_with' ? 'Registrarse con Google' : 'Iniciar sesión con Google';
          button.style.width = options.width + 'px';
          button.onclick = () => config.callback({ credential: 'google-test-credential' });
          element.appendChild(button);
        }
      } } };`,
    })
  );
}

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
  await mockGoogle(page);
  await page.route('**/auth/oauth2/google', async route => {
    expect(route.request().postDataJSON()).toEqual({ token: 'google-test-credential' });
    await route.fulfill({ status: 401, json: { message: 'Credencial de Google inválida' } });
  });
  await page.goto('/auth/login');
  const button = page.getByRole('button', { name: 'Iniciar sesión con Google' });
  await expect(button).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
  await page.screenshot({ path: testInfo.outputPath('login-google-button.png'), fullPage: true });
  await page.getByRole('tab', { name: 'Registrarse', exact: true }).click();
  await expect(
    page.getByRole('button', { name: 'Registrarse con Google', exact: true })
  ).toBeVisible();
  await page.getByRole('tab', { name: 'Iniciar sesión', exact: true }).click();
  await button.click();
  await expect(page.getByRole('alert')).toContainText('Credencial de Google inválida');
  await expect(page).toHaveURL(/\/auth\/login$/);
  expect(await page.evaluate(() => localStorage.getItem('auth_token'))).toBeNull();
});

for (const mode of ['login', 'register'] as const) {
  test(`Google ${mode} redirects and preserves the session after reload`, async ({ page }) => {
    await mockGoogle(page);
    const user = {
      id: 'google-user',
      email: 'user@gmail.com',
      username: 'googleuser',
      name: 'Google User',
    };
    await page.route('**/api/v1/**', route => route.fulfill({ json: [] }));
    let restoredSession = false;
    await page.route('**/users/me', route => {
      expect(route.request().headers()['authorization']).toBe('Bearer google-access');
      restoredSession = true;
      return route.fulfill({ json: user });
    });
    let requests = 0;
    await page.route('**/auth/oauth2/google', route => {
      requests++;
      return route.fulfill({
        json: {
          ...user,
          userId: user.id,
          accessToken: 'google-access',
          refreshToken: 'google-refresh',
          expiresIn: 3600,
        },
      });
    });
    await page.goto('/auth/login');
    if (mode === 'register')
      await page.getByRole('tab', { name: 'Registrarse', exact: true }).click();
    await page
      .getByRole('button', {
        name: mode === 'register' ? 'Registrarse con Google' : 'Iniciar sesión con Google',
        exact: true,
      })
      .click();
    await expect(page).toHaveURL(/\/welcome$/);
    expect(requests).toBe(1);
    await page.reload();
    await expect(page).toHaveURL(/\/welcome$/);
    await expect.poll(() => restoredSession).toBe(true);
    expect(
      await page.evaluate(
        () => sessionStorage.getItem('auth_token') ?? localStorage.getItem('auth_token')
      )
    ).toBe('google-access');
    expect(requests).toBe(1);
    await page.getByRole('button', { name: 'Cerrar sesión', exact: true }).click();
    await expect(page).toHaveURL(/\/auth\/login$/);
    expect(
      await page.evaluate(
        () => sessionStorage.getItem('auth_token') ?? localStorage.getItem('auth_token')
      )
    ).toBeNull();
    await page.getByRole('button', { name: 'Iniciar sesión con Google', exact: true }).click();
    await expect(page).toHaveURL(/\/welcome$/);
    expect(requests).toBe(2);
  });
}

test('Google SDK can be retried without reloading the page', async ({ page }) => {
  await page.route('https://accounts.google.com/gsi/client', route => route.abort());
  await page.goto('/auth/login');
  await expect(page.getByRole('status')).toContainText('Google no está disponible');
  await mockGoogle(page);
  await page.getByRole('button', { name: 'Reintentar Google' }).click();
  await expect(
    page.getByRole('button', { name: 'Iniciar sesión con Google', exact: true })
  ).toBeVisible();
  await expect(page.getByRole('status')).toHaveCount(0);
});
