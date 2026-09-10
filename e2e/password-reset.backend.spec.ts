import { randomUUID } from 'node:crypto';
import { setTimeout as delay } from 'node:timers/promises';
import { APIRequestContext, expect, test } from '@playwright/test';

test.skip(process.env.E2E_REAL_BACKEND !== 'true', 'Requires the local backend and MailHog');

interface CapturedEmail {
  Content: { Body: string };
}

async function readEmail(
  request: APIRequestContext,
  email: string,
  pattern: RegExp
): Promise<string> {
  let value = '';
  await expect
    .poll(
      async () => {
        const response = await request.get(
          `http://127.0.0.1:8025/api/v2/search?kind=to&query=${encodeURIComponent(email)}`
        );
        expect(response.ok()).toBe(true);
        const inbox = (await response.json()) as { items: CapturedEmail[] };
        for (const message of inbox.items) {
          const body = message.Content.Body.replace(/=\r?\n/g, '').replace(/=3D/g, '=');
          const match = body.match(pattern);
          if (match) {
            value = match[1];
            return true;
          }
        }
        return false;
      },
      { timeout: 15000 }
    )
    .toBe(true);
  return value;
}

test('registers, confirms email and logs in through the browser', async ({
  page,
  request,
}, testInfo) => {
  test.setTimeout(90000);
  const id = randomUUID().replace(/-/g, '').slice(0, 12);
  const email = `signup-e2e-${id}@example.test`;
  await page.goto('/auth/login');
  await page.getByRole('button', { name: 'Regístrate gratis' }).click();
  await page.locator('#reg-name').fill('Registration Test');
  await page.locator('#reg-username').fill(`signup_${id}`);
  await page.locator('#reg-email').fill(email);
  await page.locator('#reg-password').fill('SecurePassword123!');
  await page.locator('#reg-confirm-password').fill('SecurePassword123!');
  const registered = page.waitForResponse(response => response.url().endsWith('/auth/register'));
  await page.getByRole('button', { name: 'Crear cuenta', exact: true }).click();
  expect((await registered).status()).toBe(201);
  await expect(page).toHaveURL(/\/auth\/verify-email$/);
  await expect(page.getByRole('heading', { name: 'Revisa tu correo' })).toBeVisible();
  await expect(page.getByRole('status')).toContainText('Cuenta creada');
  await page.screenshot({
    path: testInfo.outputPath('registration-confirmation.png'),
    fullPage: true,
  });
  expect(await page.evaluate(() => localStorage.getItem('auth_token'))).toBeNull();
  await page.reload();
  await expect(page.getByRole('heading', { name: 'Revisa tu correo' })).toBeVisible();
  const token = await readEmail(request, email, /token=([A-Za-z0-9_.-]+)/);
  await page.goto(`/auth/verify-email?token=${token}`);
  await expect(page.getByRole('heading', { name: 'Correo confirmado' })).toBeVisible();
  await expect(page).not.toHaveURL(/token=/);
  await expect(page).toHaveURL(/\/auth\/login$/);
  await page.locator('#login-email').fill(email);
  await page.locator('#login-password').fill('SecurePassword123!');
  await page.getByRole('checkbox', { name: 'Recordarme' }).check();
  const loggedIn = page.waitForResponse(response => response.url().endsWith('/auth/login'));
  await page.getByRole('button', { name: 'Iniciar sesión', exact: true }).click();
  expect((await loggedIn).status()).toBe(200);
  await expect.poll(() => page.evaluate(() => localStorage.getItem('auth_token'))).toBeTruthy();
});

test('enforces MFA and keeps an unremembered session temporary', async ({
  page,
  request,
  context,
}, testInfo) => {
  test.setTimeout(120000);
  const id = randomUUID().replace(/-/g, '').slice(0, 12);
  const email = `mfa-e2e-${id}@example.test`;
  const password = 'SecurePassword123!';
  const post = (path: string, data: object) => request.post(`/api/v1/auth/${path}`, { data });
  expect(
    (await post('register', { name: 'MFA Test', username: `mfa_${id}`, email, password })).status()
  ).toBe(201);
  const emailToken = await readEmail(request, email, /token=([A-Za-z0-9_.-]+)/);
  expect((await post('verify-email', { token: emailToken })).status()).toBe(200);
  const login = await post('login', { email, password });
  expect(login.status()).toBe(200);
  const session = await login.json();
  await page.goto('/auth/login');
  await page.evaluate(tokens => {
    localStorage.setItem('auth_token', tokens.accessToken);
    localStorage.setItem('refresh_token', tokens.refreshToken);
  }, session);
  await page.goto('/settings');
  const toggle = page.getByRole('switch', { name: /Verificación en dos pasos/ });
  await expect(toggle).toBeEnabled();
  await toggle.click();
  await expect(toggle).toBeChecked();
  await expect(toggle).toBeEnabled();
  await page.evaluate(() => {
    // The authenticated setup session is cleared before testing the MFA login.
    localStorage.clear();
    sessionStorage.clear();
  });
  await page.goto('/auth/login');
  await page.locator('#login-email').fill(email);
  await page.locator('#login-password').fill(password);
  const pendingResponse = page.waitForResponse(response => response.url().endsWith('/auth/login'));
  await page.getByRole('button', { name: 'Iniciar sesión', exact: true }).click();
  const firstFactor = await pendingResponse;
  expect(firstFactor.status()).toBe(200);
  const pending = await firstFactor.json();
  expect(pending).not.toHaveProperty('accessToken');
  expect(pending).not.toHaveProperty('refreshToken');
  expect(pending.mfaChallengeToken).toEqual(expect.any(String));
  await expect(page.getByRole('heading', { name: 'Verificación en dos pasos' })).toBeVisible();
  expect(
    await page.evaluate(
      () => localStorage.getItem('auth_token') ?? sessionStorage.getItem('auth_token')
    )
  ).toBeNull();
  expect(
    (
      await request.get('/api/v1/users/me', {
        headers: { Authorization: `Bearer ${pending.mfaChallengeToken}` },
      })
    ).status()
  ).toBe(401);
  const code = await readEmail(
    request,
    email,
    /(?:verification code is:|verificaci[^:]+:) (\d{6})/
  );
  await page.getByLabel('Código de seguridad').fill(code === '000000' ? '111111' : '000000');
  await page.getByRole('button', { name: 'Verificar e ingresar' }).click();
  await expect(page.getByRole('alert')).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
  await page.screenshot({ path: testInfo.outputPath('mfa-code-error.png'), fullPage: true });
  await page.getByLabel('Código de seguridad').fill(code);
  await page.getByRole('button', { name: 'Verificar e ingresar' }).click();
  await expect.poll(() => page.evaluate(() => sessionStorage.getItem('auth_token'))).toBeTruthy();
  expect(await page.evaluate(() => localStorage.getItem('auth_token'))).toBeNull();
  expect(
    (await post('login/mfa', { challengeToken: pending.mfaChallengeToken, code })).status()
  ).toBe(401);
  await page.evaluate(() => sessionStorage.setItem('auth_token', 'expired-access'));
  const refreshed = page.waitForResponse(response => response.url().endsWith('/auth/refresh'));
  await page.goto('/profile');
  expect((await refreshed).status()).toBe(200);
  await expect(page.getByRole('button', { name: 'Cerrar sesión', exact: true })).toBeVisible();
  expect(await page.evaluate(() => localStorage.getItem('auth_token'))).toBeNull();
  const newTab = await context.newPage();
  await newTab.goto('/profile');
  await expect(newTab).toHaveURL(/\/auth\/login$/);
  await newTab.close();
});

test('resets a real account through the gateway, SMTP and browser', async ({
  page,
  request,
}, testInfo) => {
  test.setTimeout(240000);
  const id = randomUUID().replace(/-/g, '').slice(0, 12);
  const email = `reset-e2e-${id}@example.test`;
  const oldPassword = 'PreviousPass123!';
  const newPassword = 'UpdatedPass456!';
  const post = async (path: string, data: object) => {
    const send = () =>
      request.post(`/api/v1/auth/${path}`, {
        data,
        headers: { 'Accept-Language': 'en' },
      });
    const response = await send();
    if (response.status() !== 429) return response;
    // Both browser projects share an IP; honor the real login rate limiter.
    const retrySeconds = Number(response.headers()['retry-after']);
    if (!Number.isFinite(retrySeconds) || retrySeconds < 0 || retrySeconds > 120) return response;
    await delay((retrySeconds + 1) * 1000);
    return send();
  };

  const registration = await post('register', {
    email,
    username: `reset_${id}`,
    name: 'Password Reset Test',
    password: oldPassword,
  });
  expect(registration.status(), await registration.text()).toBe(201);
  const emailToken = await readEmail(request, email, /token=([A-Za-z0-9_.-]+)/);
  const privateProfile = (token: string) =>
    request.get('/api/v1/users/me', {
      headers: { Authorization: `Bearer ${token}` },
    });
  expect((await privateProfile(emailToken)).status()).toBe(401);
  expect((await post('refresh', { refreshToken: emailToken })).status()).toBe(401);
  expect((await post('verify-email', { token: 'malformed.token' })).status()).toBe(401);
  expect((await post('login', { email, password: oldPassword })).status()).toBe(401);
  expect((await post('verify-email', { token: emailToken })).status()).toBe(200);
  const previousLogin = await post('login', { email, password: oldPassword });
  expect(previousLogin.status()).toBe(200);
  const previousSession = await previousLogin.json();
  expect((await privateProfile(previousSession.accessToken)).status()).toBe(200);
  expect((await privateProfile(previousSession.refreshToken)).status()).toBe(401);
  expect((await post('refresh', { refreshToken: previousSession.accessToken })).status()).toBe(401);
  expect(
    (
      await request.get('/api/v1/auth/mfa/status', {
        headers: { 'X-User-Id': previousSession.userId },
      })
    ).status()
  ).toBe(401);
  for (let attempt = 0; attempt < 5; attempt++) {
    const identifier = attempt % 2 === 0 ? email : `reset_${id}`;
    expect(
      (await post('login', { email: identifier, password: 'WrongPassword123!' })).status()
    ).toBe(401);
  }
  expect((await post('login', { email, password: oldPassword })).status()).toBe(423);
  expect((await post('login', { email: `reset_${id}`, password: oldPassword })).status()).toBe(423);

  const challengeResponse = await post('forgot-password', { email });
  expect(challengeResponse.status()).toBe(200);
  const { challengeToken: lockedChallenge } = await challengeResponse.json();
  const firstCode = await readEmail(request, email, /verification code is: (\d{6})/);
  const wrongCode = firstCode === '000000' ? '111111' : '000000';
  for (let attempt = 0; attempt < 3; attempt++) {
    expect(
      (
        await post('verify-reset-code', { challengeToken: lockedChallenge, code: wrongCode })
      ).status()
    ).toBe(401);
  }
  expect(
    (await post('verify-reset-code', { challengeToken: lockedChallenge, code: firstCode })).status()
  ).toBe(401);

  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto('/auth/forgot-password');
  const corsStatus = await page.evaluate(async () => {
    const response = await fetch('http://localhost:8080/api/v1/auth/forgot-password', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'Accept-Language': 'en' },
      body: JSON.stringify({ email: 'nonexistent-cors-check@example.test' }),
    });
    return response.status;
  });
  expect(corsStatus).toBe(200);
  await page.getByLabel('Correo electrónico').fill(email);
  const newChallengeRequest = page.waitForResponse(response =>
    response.url().endsWith('/auth/forgot-password')
  );
  await page.getByRole('button', { name: 'Enviar código', exact: true }).click();
  const newChallengeResponse = await newChallengeRequest;
  expect(newChallengeResponse.status()).toBe(200);
  const { challengeToken } = await newChallengeResponse.json();
  expect(challengeToken).not.toBe(lockedChallenge);
  const code = await readEmail(
    request,
    email,
    /(?:verification code is:|verificaci[^:]+:) (\d{6})/
  );
  for (let index = 0; index < 6; index++) {
    await page.getByRole('textbox', { name: `Dígito ${index + 1}`, exact: true }).fill(code[index]);
  }
  await page.getByRole('button', { name: 'Verificar código', exact: true }).click();
  await expect(page.locator('#reset-new-password')).toBeVisible();
  await page.locator('#reset-new-password').fill(newPassword);
  await page.locator('#reset-confirm-password').fill(newPassword);
  await page.getByRole('button', { name: 'Restablecer contraseña', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Contraseña actualizada' })).toBeVisible();
  await page.screenshot({ path: testInfo.outputPath('real-backend-success.png'), fullPage: true });
  await expect(page).toHaveURL(/\/auth\/login$/);

  expect((await post('login', { email, password: oldPassword })).status()).toBe(401);
  const currentLogin = await post('login', { email, password: newPassword });
  expect(currentLogin.status()).toBe(200);
  const currentSession = await currentLogin.json();
  expect((await post('refresh', { refreshToken: previousSession.refreshToken })).status()).toBe(
    401
  );
  expect(
    (await post('reset-password', { challengeToken, newPassword: oldPassword })).status()
  ).toBe(401);

  await page.evaluate(refreshToken => {
    localStorage.setItem('auth_token', 'rejected-access-token');
    localStorage.setItem('refresh_token', refreshToken);
  }, currentSession.refreshToken);
  const renewalResponse = page.waitForResponse(response =>
    response.url().endsWith('/auth/refresh')
  );
  await page.goto('/profile');
  expect((await renewalResponse).status()).toBe(200);
  await expect(page.getByRole('button', { name: 'Cerrar sesión', exact: true })).toBeVisible();
  expect(await page.evaluate(() => localStorage.getItem('auth_token'))).not.toBe(
    'rejected-access-token'
  );
  await page.getByRole('button', { name: 'Cerrar sesión', exact: true }).click();
  const logoutResponse = page.waitForResponse(response => response.url().endsWith('/auth/logout'));
  await page
    .getByRole('dialog')
    .getByRole('button', { name: 'Cerrar sesión', exact: true })
    .click();
  expect((await logoutResponse).status()).toBe(204);
  await expect(page).toHaveURL(/\/auth\/login$/);
  expect(await page.evaluate(() => localStorage.getItem('auth_token'))).toBeNull();
  expect(await page.evaluate(() => localStorage.getItem('refresh_token'))).toBeNull();
});
