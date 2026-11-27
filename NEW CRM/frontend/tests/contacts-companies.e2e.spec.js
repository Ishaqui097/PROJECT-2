const { test, expect } = require('@playwright/test');

test.describe('Contacts and companies with the live CRM API', () => {
  test.skip(process.env.FORZA_RUN_CRM_E2E !== 'true', 'Set FORZA_RUN_CRM_E2E=true with PostgreSQL and the local-profile API running.');

  test('creates, searches, edits, relates and safely deletes CRM records', async ({ page }) => {
    const suffix = `${Date.now()}`;
    const companyName = `E2E Company ${suffix}`;
    const firstName = 'Riya';
    const lastName = `Test${suffix}`;
    const contactName = `${firstName} ${lastName}`;

    await page.goto('/login');
    const localSignIn = page.getByRole('button', { name: 'Local sign in' });
    if (await localSignIn.isVisible()) await localSignIn.click();
    await expect(page).toHaveURL(/\/$/);
    await expect(page.getByText('Local Workspace Owner', { exact: true })).toBeVisible();

    await page.getByRole('link', { name: 'Companies' }).click();
    await page.getByRole('button', { name: 'New company' }).click();
    await page.getByLabel('Company name').fill(companyName);
    await page.getByLabel('Website').fill('https://example.test');
    await page.getByRole('dialog').getByLabel('Industry').fill('Testing');
    await page.getByRole('button', { name: 'Create company' }).click();
    await expect(page.getByText('Company created.')).toBeVisible();
    await page.getByRole('link', { name: companyName }).first().click();
    await expect(page.getByRole('heading', { name: companyName })).toBeVisible();

    await page.getByRole('navigation').getByRole('link', { name: 'Contacts' }).click();
    await page.getByRole('button', { name: 'New contact' }).click();
    await page.getByLabel('First name').fill(firstName);
    await page.getByLabel('Last name').fill(lastName);
    await page.getByLabel('Email').fill(`riya.${suffix}@example.test`);
    await page.getByLabel('Job title').fill('Operations Lead');
    await page.getByRole('dialog').getByLabel('Company').selectOption({ label: companyName });
    await page.getByRole('button', { name: 'Create contact' }).click();
    await expect(page.getByText('Contact created.')).toBeVisible();
    await expect(page.getByRole('link', { name: contactName })).toBeVisible();

    await page.getByLabel('Search contacts').fill(contactName);
    await page.getByRole('button', { name: 'Search', exact: true }).click();
    await expect(page.getByRole('link', { name: contactName })).toBeVisible();
    await page.getByRole('link', { name: contactName }).click();
    await page.getByRole('button', { name: 'Edit contact' }).click();
    await page.getByLabel('Job title').fill('Regional Operations Lead');
    await page.getByRole('button', { name: 'Save changes' }).click();
    await expect(page.getByText('Contact updated.')).toBeVisible();
    await expect(page.getByText('Regional Operations Lead')).toBeVisible();

    await page.getByRole('link', { name: companyName }).first().click();
    await expect(page.getByRole('heading', { name: 'Associated contacts' })).toBeVisible();
    await expect(page.getByRole('link', { name: contactName })).toBeVisible();
    page.once('dialog', (dialog) => dialog.accept());
    await page.getByRole('button', { name: 'Delete' }).click();
    await expect(page.getByText(/still has contacts/i)).toBeVisible();

    await page.getByRole('link', { name: contactName }).click();
    await expect(page).toHaveURL(/\/contacts\/[^/]+$/);
    page.once('dialog', (dialog) => dialog.accept());
    await page.getByRole('button', { name: 'Delete' }).click();
    await expect(page).toHaveURL(/\/contacts$/);

    await page.getByRole('link', { name: 'Companies' }).click();
    await page.getByLabel('Search companies').fill(companyName);
    await page.getByRole('button', { name: 'Search', exact: true }).click();
    await expect(page.getByRole('link', { name: companyName })).toBeVisible();
    page.once('dialog', (dialog) => dialog.accept());
    await page.getByRole('button', { name: 'Delete' }).click();
  });
});
