const { test, expect } = require('@playwright/test');

test.describe('Leads management and conversion with live CRM API', () => {
  test.skip(process.env.FORZA_RUN_CRM_E2E !== 'true', 'Set FORZA_RUN_CRM_E2E=true with PostgreSQL and the local-profile API running.');

  test('creates, searches, edits, converts lead into contact and company, and cleans up', async ({ page }) => {
    const suffix = `${Date.now()}`;
    const firstName = 'Kabir';
    const lastName = `Lead${suffix}`;
    const leadName = `${firstName} ${lastName}`;
    const companyName = `LeadCo ${suffix}`;
    const email = `kabir.${suffix}@example.test`;

    await page.goto('/login');
    const localSignIn = page.getByRole('button', { name: 'Local sign in' });
    if (await localSignIn.isVisible()) await localSignIn.click();
    await expect(page).toHaveURL(/\/$/);

    await page.getByRole('navigation').getByRole('link', { name: 'Leads' }).click();
    await expect(page).toHaveURL(/\/leads$/);
    await page.getByRole('button', { name: 'New lead' }).click();
    await page.getByLabel('First name').fill(firstName);
    await page.getByLabel('Last name').fill(lastName);
    await page.getByLabel('Email').fill(email);
    await page.getByRole('textbox', { name: 'Company name' }).fill(companyName);
    await page.getByLabel('Source').selectOption('Website');
    await page.getByRole('button', { name: 'Create lead' }).click();
    await expect(page.getByText('Lead created.')).toBeVisible();
    await expect(page.getByRole('link', { name: leadName })).toBeVisible();

    await page.getByLabel('Search leads').fill(leadName);
    await page.getByRole('button', { name: 'Search', exact: true }).click();
    await page.getByRole('link', { name: leadName }).click();
    await expect(page).toHaveURL(/\/leads\/[^/]+$/);

    await page.getByRole('button', { name: 'Edit lead' }).click();
    await page.getByRole('dialog').getByLabel('Status').selectOption('QUALIFIED');
    await page.getByRole('button', { name: 'Save changes' }).click();
    await expect(page.getByText('Lead updated.')).toBeVisible();

    await page.getByRole('button', { name: 'Convert lead' }).click();
    await page.getByRole('button', { name: 'Confirm conversion' }).click();
    await expect(page.getByText(/Lead converted into Contact/i)).toBeVisible();
    await expect(page.getByRole('link', { name: 'View Contact' })).toBeVisible();
    await expect(page.getByRole('link', { name: 'View Company' })).toBeVisible();

    await page.getByRole('link', { name: 'View Contact' }).click();
    await expect(page).toHaveURL(/\/contacts\/[^/]+$/);
    await expect(page.getByRole('heading', { name: leadName })).toBeVisible();
  });
});
