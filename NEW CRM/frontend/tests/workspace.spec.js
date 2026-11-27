const { test, expect } = require('@playwright/test');

test('workspace foundation renders its service status and planned modules', async ({ page }) => {
  await page.goto('/');
  await expect(page.getByRole('heading', { name: 'Bring the next action into focus.' })).toBeVisible();
  await expect(page.getByRole('navigation', { name: 'Workspace modules' }).getByText('Dashboard')).toBeVisible();
  await expect(page.getByText('Contacts & companies')).toBeVisible();
  await expect(page.getByRole('status')).toContainText(/API (available|not connected)/);
});
