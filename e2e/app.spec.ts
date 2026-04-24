import { test, expect } from '@playwright/test';

test.describe('App', () => {
  test('should display app title', async ({ page }) => {
    await page.goto('/');
    await expect(page).toHaveTitle(/Ticks/);
  });
});
