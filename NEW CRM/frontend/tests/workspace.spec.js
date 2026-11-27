const { test, expect } = require('@playwright/test');

test('workspace foundation renders its service status and planned modules', async ({ page }) => {
  await page.goto('/');
  await expect(page.getByRole('heading', { name: 'Start with the people and companies you serve.' })).toBeVisible();
  await expect(page.getByRole('navigation', { name: 'Workspace modules' }).getByText('Dashboard')).toBeVisible();
  await expect(page.getByText('Contacts & companies')).toBeVisible();
  await expect(page.getByRole('status').filter({ hasText: 'API' })).toContainText(/API (available|not connected)/);
  await page.getByRole('link', { name: 'Contacts' }).click();
  await expect(page.getByRole('heading', { name: 'Contacts', exact: true })).toBeVisible();
  await expect(page.locator('.error-banner')).toContainText('Sign in to access CRM records.');
  await page.getByRole('link', { name: 'Companies' }).click();
  await expect(page.getByRole('heading', { name: 'Companies', exact: true })).toBeVisible();
  await expect(page.locator('.error-banner')).toContainText('Sign in to access CRM records.');
});
