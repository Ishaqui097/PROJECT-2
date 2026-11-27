const { test, expect } = require('@playwright/test');

test.describe('End-to-end Signup, Onboarding, Login & Password Recovery', () => {
  test.skip(process.env.FORZA_RUN_CRM_E2E !== 'true', 'Set FORZA_RUN_CRM_E2E=true with PostgreSQL and the local-profile API running.');

  test('signs up, completes 3-step onboarding, accesses dashboard, signs out, resets password, and signs back in', async ({ page }) => {
    const suffix = `${Date.now()}`;
    const email = `owner.${suffix}@example.test`;
    const workspaceName = `Forza Workspace ${suffix}`;

    await page.goto('/signup');
    await page.getByLabel('First name').fill('Riya');
    await page.getByLabel('Last name').fill('Kapoor');
    await page.getByLabel('Work email').fill(email);
    await page.getByLabel('Password', { exact: true }).fill('StrongPass1!');
    await page.getByLabel('Confirm password', { exact: true }).fill('StrongPass1!');
    await page.getByRole('button', { name: 'Create account' }).click();

    await expect(page).toHaveURL(/\/onboarding$/);
    await expect(page.getByRole('heading', { name: 'Confirm your personal profile' })).toBeVisible();
    await expect(page.getByLabel('First name')).toHaveValue('Riya');
    await page.getByLabel('Job title (optional)').fill('Operations Director');
    await page.getByLabel(/Phone/i).fill('+1 555 010 2020');
    await page.getByRole('button', { name: 'Continue' }).click();

    await expect(page.getByRole('heading', { name: 'Create your workspace' })).toBeVisible();
    await page.getByLabel(/Workspace \/ company name/i).fill(workspaceName);
    await page.getByLabel(/Company website/i).fill('https://forza.example.com');
    await page.getByLabel('Industry (optional)').fill('SaaS');
    await page.getByRole('button', { name: 'Review setup' }).click();

    await expect(page.getByRole('heading', { name: 'Review and launch workspace' })).toBeVisible();
    await expect(page.getByText(workspaceName)).toBeVisible();

    // Verify Back preserves entered information
    await page.getByRole('button', { name: 'Back' }).click();
    await expect(page.getByLabel('Workspace / company name')).toHaveValue(workspaceName);
    await page.getByRole('button', { name: 'Review setup' }).click();

    await page.getByRole('button', { name: 'Complete setup' }).click();
    await expect(page).toHaveURL(/\/$/);
    await expect(page.getByRole('heading', { name: 'Start with the people and companies you serve.' })).toBeVisible();

    // Completed users should not see onboarding again
    await page.goto('/onboarding');
    await expect(page).toHaveURL(/\/$/);

    // Sign out
    await page.getByRole('button', { name: 'Sign out' }).click();
    await expect(page).toHaveURL(/\/login$/);

    // Password recovery flow
    await page.getByRole('link', { name: 'Forgot password?' }).click();
    await expect(page).toHaveURL(/\/forgot-password$/);
    await expect(page.getByRole('heading', { name: 'Forgot your password?' })).toBeVisible();
    await page.getByLabel('Work email').fill(email);
    await page.getByRole('button', { name: 'Send reset instructions' }).click();
    await page.getByRole('link', { name: 'Continue to reset password' }).click();

    await page.getByLabel('New password', { exact: true }).fill('UpdatedPass2!');
    await page.getByLabel('Confirm new password', { exact: true }).fill('UpdatedPass2!');
    await page.getByRole('button', { name: 'Update password' }).click();
    await expect(page.getByText(/Password has been reset/i)).toBeVisible();

    await page.getByRole('link', { name: 'Sign in with your new password' }).click();
    await page.getByLabel('Work email').fill(email);
    await page.getByLabel('Password', { exact: true }).fill('UpdatedPass2!');
    await page.getByRole('button', { name: 'Sign in', exact: true }).click();
    await expect(page).toHaveURL(/\/$/);
  });
});
