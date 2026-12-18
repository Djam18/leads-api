import { randomUUID } from 'node:crypto';
import { expect, test } from '@playwright/test';

test.beforeEach(async ({ page }) => {
  await page.goto('/');
  await expect(page.getByRole('heading', { name: 'Se connecter' })).toBeVisible();
});

test('allows users to show and hide their password', async ({ page }) => {
  const password = page.getByLabel('Mot de passe', { exact: true });
  await expect(password).toHaveAttribute('type', 'password');
  await page.getByRole('button', { name: 'Afficher' }).click();
  await expect(password).toHaveAttribute('type', 'text');
  await page.getByRole('button', { name: 'Masquer' }).click();
  await expect(password).toHaveAttribute('type', 'password');
});

test('keeps the form usable after a rejected sign-in', async ({ page }) => {
  await page.getByRole('textbox', { name: 'Adresse e-mail' }).fill(`inconnu-${randomUUID()}@acc.test`);
  await page.getByLabel('Mot de passe', { exact: true }).fill('Mot de passe de test');
  await page.getByRole('button', { name: 'Se connecter' }).click();

  await expect(page.getByRole('alert')).toHaveText(
    'Connexion refusée. Vérifiez votre adresse e-mail et votre mot de passe, puis réessayez.',
  );
  await expect(page.getByRole('button', { name: 'Se connecter' })).toBeEnabled();
});

test('preserves the session after reload and closes it on sign-out', async ({ page }) => {
  const { ACC_ADMIN_EMAIL: email, ACC_ADMIN_PASSWORD: password } = process.env;
  if (!email || !password) throw new Error('Chargez les identifiants du compte de test avant de lancer Playwright.');

  await page.getByRole('textbox', { name: 'Adresse e-mail' }).fill(email);
  await page.getByLabel('Mot de passe', { exact: true }).fill(password);
  await page.getByRole('button', { name: 'Se connecter' }).click();
  await expect(page.getByRole('heading', { name: 'Votre compte' })).toBeVisible();

  await page.reload();
  await expect(page.getByRole('heading', { name: 'Votre compte' })).toBeVisible();
  await expect(page.getByText(email, { exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'Se déconnecter' }).click();

  await expect(page.getByRole('heading', { name: 'Se connecter' })).toBeVisible();
  await page.reload();
  await expect(page.getByRole('heading', { name: 'Se connecter' })).toBeVisible();
});
