const { test, expect } = require('@playwright/test');

test.describe('FORZA AI Assistant integration', () => {
  test.skip(process.env.FORZA_RUN_CRM_E2E !== 'true', 'Set FORZA_RUN_CRM_E2E=true with PostgreSQL and the local-profile API running.');

  test('opens FORZA AI drawer and retrieves live CRM workspace summary', async ({ page }) => {
    await page.goto('/login');
    const localSignIn = page.getByRole('button', { name: 'Local sign in' });
    if (await localSignIn.isVisible()) await localSignIn.click();
    await expect(page).toHaveURL(/\/$/);

    await page.getByRole('button', { name: 'Open FORZA AI assistant' }).click();
    await expect(page.getByRole('dialog', { name: 'FORZA AI Assistant' })).toBeVisible();

    await page.getByRole('button', { name: 'Summarize our workspace CRM data' }).click();
    await expect(page.getByText(/Workspace Totals:/i)).toBeVisible();
    await expect(page.getByText(/Tools: list_contacts, list_companies, list_leads/i)).toBeVisible();
  });
});
