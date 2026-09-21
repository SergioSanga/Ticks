import { test, expect } from '@playwright/test';

test('recovers a password with retry, digit correction and success confirmation', async ({
  page,
}, testInfo) => {
  let verificationAttempts = 0;
  await page.route('**/api/v1/auth/forgot-password', route =>
    route.fulfill({
      json: { challengeToken: 'reset-challenge' },
    })
  );
  await page.route('**/api/v1/auth/verify-reset-code', route => {
    verificationAttempts++;
    expect(route.request().postDataJSON()).toEqual({
      challengeToken: 'reset-challenge',
      code: '123456',
    });
    return verificationAttempts === 1
      ? route.fulfill({ status: 401, json: { message: 'El código no es válido' } })
      : route.fulfill({ status: 204 });
  });
  await page.route('**/api/v1/auth/reset-password', route => {
    expect(route.request().postDataJSON()).toEqual({
      challengeToken: 'reset-challenge',
      newPassword: 'NewPass123!',
    });
    return route.fulfill({ status: 204 });
  });

  await page.goto('/auth/forgot-password');
  await expect(page.getByRole('heading', { name: 'Restablecer contraseña' })).toBeVisible();
  await expect
    .poll(() =>
      page.locator('.reset-brand img').evaluate((image: HTMLImageElement) => image.naturalWidth)
    )
    .toBeGreaterThan(0);
  await page.screenshot({ path: testInfo.outputPath('email.png'), fullPage: true });
  await page.getByLabel('Correo electrónico').fill('jane@example.com');
  await page.getByRole('button', { name: 'Enviar código', exact: true }).click();
  await expect(page.getByText('jane@example.com', { exact: true })).toBeVisible();
  for (let index = 0; index < 6; index++) {
    await page
      .getByRole('textbox', { name: `Dígito ${index + 1}`, exact: true })
      .fill(String(index + 1));
  }
  await page.getByRole('textbox', { name: 'Dígito 6', exact: true }).fill('');
  await expect(page.getByRole('button', { name: 'Verificar código', exact: true })).toBeDisabled();
  await page.getByRole('textbox', { name: 'Dígito 6', exact: true }).fill('6');
  expect(verificationAttempts).toBe(0);
  await page.getByRole('button', { name: 'Verificar código', exact: true }).click();
  await expect(page.getByRole('alert')).toContainText('El código no es válido');
  await page.screenshot({ path: testInfo.outputPath('code-error.png'), fullPage: true });
  await page.getByRole('button', { name: 'Verificar código', exact: true }).click();
  await expect(page.locator('#reset-new-password')).toBeVisible();
  await page.locator('#reset-new-password').fill('NewPass123!');
  await page.locator('#reset-confirm-password').fill('Different123!');
  await page.getByRole('button', { name: 'Restablecer contraseña', exact: true }).click();
  await expect(page.getByRole('alert')).toContainText('Las contraseñas no coinciden');
  await page.locator('#reset-confirm-password').fill('NewPass123!');
  await page.getByRole('button', { name: 'Mostrar contraseña', exact: true }).first().click();
  await expect(page.locator('#reset-new-password')).toHaveAttribute('type', 'text');
  await page.screenshot({ path: testInfo.outputPath('password.png'), fullPage: true });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBe(
    true
  );
  await page.getByRole('button', { name: 'Restablecer contraseña', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Contraseña actualizada' })).toBeVisible();
  await page.screenshot({ path: testInfo.outputPath('success.png'), fullPage: true });
  await expect(page).toHaveURL(/\/auth\/login$/);
});
