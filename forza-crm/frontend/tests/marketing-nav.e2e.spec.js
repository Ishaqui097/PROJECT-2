const { test, expect } = require('@playwright/test');

test.describe('Marketing & CRM Dual-Tier Navigation and Marketing Hub', () => {
  test.skip(process.env.FORZA_RUN_CRM_E2E !== 'true', 'Set FORZA_RUN_CRM_E2E=true with PostgreSQL and the local-profile API running.');

  test('switches panels, verifies sidebar brand removal, and exercises Marketing Hub modules', async ({ page }) => {
    await page.goto('/login');
    const localSignIn = page.getByRole('button', { name: 'Local sign in' });
    if (await localSignIn.isVisible()) await localSignIn.click();
    await expect(page).toHaveURL(/\/$/);

    // Secondary sidebar header "FORZA CRM" should be removed, leaving only the left rail "F"
    await expect(page.locator('.panel-brand')).toHaveCount(0);
    await expect(page.locator('.rail-brand .brand-symbol')).toHaveText('F');

    // Switch primary rail to Marketing
    await page.getByRole('tab', { name: 'Marketing' }).click();
    await expect(page.getByRole('navigation').getByRole('link', { name: /AEO/i })).toBeVisible();
    await expect(page.getByRole('navigation').getByRole('link', { name: 'Campaigns' })).toBeVisible();
    await expect(page.getByRole('navigation').getByRole('link', { name: 'Brand Management' })).toBeVisible();

    // Navigate to Campaigns and create a real campaign
    await page.getByRole('navigation').getByRole('link', { name: 'Campaigns' }).click();
    await expect(page).toHaveURL(/\/marketing\/campaigns$/);
    await expect(page.getByRole('heading', { name: 'Campaigns' })).toBeVisible();

    const campaignName = `E2E Launch ${Date.now()}`;
    await page.getByPlaceholder('Q4 Enterprise Launch').fill(campaignName);
    await page.getByRole('button', { name: 'Create Campaign' }).click();
    await expect(page.getByText(campaignName)).toBeVisible();

    // Navigate to AEO, SEO, Email Marketing, Brand Management
    await page.getByRole('navigation').getByRole('link', { name: /AEO/i }).click();
    await expect(page).toHaveURL(/\/marketing\/aeo$/);
    await expect(page.getByRole('heading', { name: /AEO/i })).toBeVisible();

    await page.getByRole('navigation').getByRole('link', { name: 'Brand Management' }).click();
    await expect(page).toHaveURL(/\/marketing\/brand-management$/);
    await expect(page.getByRole('heading', { name: 'Brand Management' })).toBeVisible();

    // Switch primary rail to Sales
    await page.getByRole('tab', { name: 'Sales' }).click();
    await expect(page.getByRole('navigation').getByRole('link', { name: 'Sales Workspace' })).toBeVisible();
    await page.getByRole('navigation').getByRole('link', { name: 'Sales Workspace' }).click();
    await expect(page).toHaveURL(/\/sales\/workspace$/);
    await expect(page.getByRole('heading', { name: 'Sales Workspace' })).toBeVisible();

    // Switch back to CRM
    await page.getByRole('tab', { name: 'CRM' }).click();
    await expect(page.getByRole('navigation').getByRole('link', { name: 'Contacts' })).toBeVisible();
  });
});
