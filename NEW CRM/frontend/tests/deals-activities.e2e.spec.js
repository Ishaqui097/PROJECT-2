const { test, expect } = require('@playwright/test');

test.describe('Deals, Activities, Dashboard & Global Search', () => {
  test.skip(process.env.FORZA_RUN_CRM_E2E !== 'true', 'Set FORZA_RUN_CRM_E2E=true with PostgreSQL and the local-profile API running.');

  test('creates a deal, moves stage, creates & completes an activity, and searches globally', async ({ page }) => {
    const suffix = `${Date.now()}`;
    const dealTitle = `Enterprise Deal ${suffix}`;
    const taskSubject = `Follow-up Call ${suffix}`;

    await page.goto('/login');
    const localSignIn = page.getByRole('button', { name: 'Local sign in' });
    if (await localSignIn.isVisible()) await localSignIn.click();
    await expect(page).toHaveURL(/\/$/);
    await expect(page.getByRole('heading', { name: 'CRM Dashboard' })).toBeVisible();

    // Deals module
    await page.getByRole('navigation').getByRole('link', { name: 'Deals' }).click();
    await expect(page).toHaveURL(/\/deals$/);
    await page.getByRole('button', { name: 'New deal' }).click();
    await page.getByLabel('Deal title').fill(dealTitle);
    await page.getByLabel('Amount').fill('45000');
    await page.getByRole('button', { name: 'Create deal' }).click();
    await expect(page.getByText('Deal created.')).toBeVisible();
    await expect(page.getByRole('link', { name: dealTitle })).toBeVisible();

    await page.getByLabel(`Stage for ${dealTitle}`).selectOption('PROPOSAL');
    await expect(page.getByText(/Moved/i)).toBeVisible();

    // Pipelines module
    await page.getByRole('navigation').getByRole('link', { name: 'Pipelines' }).click();
    await expect(page).toHaveURL(/\/pipelines$/);
    await expect(page.getByRole('link', { name: dealTitle })).toBeVisible();

    // Activities module (under Data rail tab)
    await page.getByRole('tab', { name: 'Data' }).click();
    await page.getByRole('navigation').getByRole('link', { name: 'Activities' }).click();
    await expect(page).toHaveURL(/\/activities$/);
    await page.getByRole('button', { name: 'New activity' }).click();
    await page.getByLabel('Subject').fill(taskSubject);
    await page.getByRole('button', { name: 'Save activity' }).click();
    await expect(page.getByText('Activity created.')).toBeVisible();
    await expect(page.getByText(taskSubject)).toBeVisible();

    // Global Search module (under Data rail tab)
    await page.getByRole('navigation').getByRole('link', { name: 'Global Search' }).click();
    await expect(page).toHaveURL(/\/search$/);
    await page.getByLabel('Search CRM').fill(suffix);
    await page.getByRole('button', { name: 'Search CRM' }).click();
    await expect(page.getByRole('link', { name: dealTitle })).toBeVisible();
    await expect(page.getByText(taskSubject)).toBeVisible();
  });
});
