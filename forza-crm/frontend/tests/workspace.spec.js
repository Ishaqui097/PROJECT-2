const { test, expect } = require('@playwright/test');

test.describe('Authentication routing and UI validation', () => {
  test('unauthenticated users are redirected from protected CRM routes to login', async ({ page }) => {
    await page.goto('/');
    await expect(page).toHaveURL(/\/login$/);
    await expect(page.getByRole('heading', { name: 'Sign in to FORZA-CRM' })).toBeVisible();

    await page.goto('/contacts');
    await expect(page).toHaveURL(/\/login$/);

    await page.goto('/companies');
    await expect(page).toHaveURL(/\/login$/);

    await page.goto('/mail');
    await expect(page).toHaveURL(/\/login$/);

    await page.goto('/onboarding');
    await expect(page).toHaveURL(/\/login$/);
  });

  test('auth pages render cleanly with client validation and navigation', async ({ page }) => {
    await page.goto('/login');
    await page.getByRole('link', { name: 'Create an account' }).click();
    await expect(page).toHaveURL(/\/signup$/);
    await expect(page.getByRole('heading', { name: 'Create your FORZA-CRM account' })).toBeVisible();

    await page.getByLabel('First name').fill('Aarav');
    await page.getByLabel('Last name').fill('Sharma');
    await page.getByLabel('Work email').fill('invalid-email');
    await page.getByLabel('Password', { exact: true }).fill('weak');
    await page.getByLabel('Confirm password', { exact: true }).fill('different');
    await page.getByRole('button', { name: 'Create account' }).click();

    await expect(page.getByText('Enter a valid work email address.')).toBeVisible();
    await expect(page.getByText('Password must meet all requirements below.')).toBeVisible();
    await expect(page.getByText('Passwords do not match.')).toBeVisible();

    await page.getByRole('link', { name: 'Sign in' }).click();
    await expect(page).toHaveURL(/\/login$/);

    await page.getByRole('link', { name: 'Forgot password?' }).click();
    await expect(page).toHaveURL(/\/forgot-password$/);
    await expect(page.getByRole('heading', { name: 'Forgot your password?' })).toBeVisible();
  });

  test('signed-in workspace opens Mail and shows provider-backed empty state', async ({ page }) => {
    await page.goto('/login');
    await page.getByRole('button', { name: 'Local sign in' }).click();
    await expect(page).toHaveURL(/\/$/);

    await page.goto('/mail');
    await expect(page.getByRole('heading', { name: 'Mail', exact: true })).toBeVisible();
    await expect(page.getByText('Connect an email account')).toBeVisible();
    await expect(page.getByRole('button', { name: 'Connect Google' })).toBeVisible();
    await expect(page.getByRole('button', { name: 'Connect Microsoft' })).toBeVisible();
  });
});
