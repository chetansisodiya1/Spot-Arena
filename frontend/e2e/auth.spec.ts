import { expect, test } from '@playwright/test';

test('sign-in matches the configured authentication mode', async ({ page }) => {
  await page.goto('/');
  await page.getByRole('link', { name: 'Log in', exact: true }).first().click();
  await page.waitForURL((url) => url.pathname === '/login' || url.pathname === '/trade', { timeout: 15_000 });

  if (new URL(page.url()).pathname === '/login') {
    await expect(page.getByRole('heading', { name: 'Sign in to trade' })).toBeVisible();
    await expect(page.getByText('Google sign-in is not configured')).toHaveCount(0);
    await expect(page.getByRole('button', { name: /Continue with Google/i })).toBeVisible();
    await page.waitForFunction(() => Boolean((window as unknown as { google?: unknown }).google));
    await expect(
      page.locator('div[role="button"][aria-labelledby="button-label"]').first(),
    ).toBeVisible({ timeout: 15_000 });
    await expect(page.locator('main [role="alert"]')).toHaveCount(0);
    return;
  }

  await expect(page).toHaveURL('/trade');
  const nameGate = page.getByRole('heading', { name: 'Welcome aboard. Pick your name.' });
  const profile = page.getByRole('link', { name: 'Your profile' });
  await Promise.race([nameGate.waitFor(), profile.waitFor()]);
  if (await nameGate.isVisible()) {
    await page.getByRole('button', { name: 'Start trading' }).click();
  }
  await expect(profile).toBeVisible();
});
