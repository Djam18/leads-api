import { expect, test } from '@playwright/test';

test('relaie les routes API distinctement des routes du portail', async ({ request }) => {
  const session = await request.get('/api/v1/auth/session');
  expect(session.status()).toBe(401);
  expect(session.headers()['content-type']).toContain('application/json');

  const portal = await request.get('/admin/comptes');
  expect(portal.ok()).toBe(true);
  expect(portal.headers()['content-type']).toContain('text/html');
});

test('affiche un diagnostic si le serveur renvoie le HTML du portail au lieu du JSON', async ({ page }) => {
  await page.route('**/api/v1/auth/session', route => route.fulfill({
    status: 200,
    contentType: 'text/html',
    body: '<!doctype html><title>ACC</title>',
  }));
  await page.goto('/admin/comptes');
  await expect(page.getByRole('heading', { name: 'Espace indisponible' })).toBeVisible();
  await expect(page.getByRole('alert')).toContainText('Vérifiez que le portail est relié à l’API.');
});
