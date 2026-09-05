import { randomUUID } from 'node:crypto';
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

test('resets a real account through the gateway, SMTP and browser', async ({
  page,
  request,
}, testInfo) => {
  test.setTimeout(120000);
  const id = randomUUID().replace(/-/g, '').slice(0, 12);
  const email = `reset-e2e-${id}@example.test`;
  const oldPassword = 'PreviousPass123!';
  const newPassword = 'UpdatedPass456!';
  const post = (path: string, data: object) =>
    request.post(`/api/v1/auth/${path}`, {
      data,
      headers: { 'Accept-Language': 'en' },
    });

  const registration = await post('register', {
    email,
    username: `reset_${id}`,
    name: 'Password Reset Test',
    password: oldPassword,
  });
  expect(registration.status(), await registration.text()).toBe(201);
  const emailToken = await readEmail(request, email, /token=([A-Za-z0-9_.-]+)/);
  expect((await post('verify-email', { token: emailToken })).status()).toBe(200);
  const previousLogin = await post('login', { email, password: oldPassword });
  expect(previousLogin.status()).toBe(200);
  const previousSession = await previousLogin.json();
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
