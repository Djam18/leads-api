import { randomUUID } from 'node:crypto';
import { expect, test } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

const initialPassword = 'Mot de passe initial 2026';
const newPassword = 'Nouveau mot de passe 2026';

function fixtureAccount() {
  const unique = randomUUID();
  return { name: `Camille ${unique.slice(0, 7)}`, email: `w02-${unique}@acc.test` };
}

async function signIn(page, email, password) {
  await page.goto('/');
  await page.getByRole('textbox', { name: 'Adresse e-mail' }).fill(email);
  await page.getByLabel('Mot de passe', { exact: true }).fill(password);
  await page.getByRole('button', { name: 'Se connecter' }).click();
  await expect(page.getByRole('heading', { name: 'Votre compte' })).toBeVisible();
}

async function admin(page) {
  const { ACC_ADMIN_EMAIL, ACC_ADMIN_PASSWORD } = process.env;
  if (!ACC_ADMIN_EMAIL || !ACC_ADMIN_PASSWORD) throw new Error('Chargez les identifiants du compte de test.');
  await signIn(page, ACC_ADMIN_EMAIL, ACC_ADMIN_PASSWORD);
  await page.getByRole('button', { name: 'Administrer les comptes' }).click();
  await expect(page.getByRole('heading', { name: 'Administration des comptes' })).toBeVisible();
}

async function invite(page, account) {
  await page.getByRole('button', { name: 'Inviter un utilisateur' }).click();
  const invitation = page.getByRole('dialog');
  await invitation.getByLabel('Nom complet').fill(account.name);
  await invitation.getByLabel('Adresse e-mail').fill(account.email);
  await invitation.getByLabel('Rôle').selectOption('assistant');
  await invitation.getByRole('button', { name: 'Envoyer l’invitation' }).click();
  await expect(page.getByText('Invitation mise en file d’envoi.')).toBeVisible();
}

async function mailLink(request, address, fragment, differentFrom) {
  const mailpit = process.env.ACC_MAILPIT_URL || 'http://127.0.0.1:8025';
  const url = new URL('/view/latest.txt', mailpit);
  url.searchParams.set('query', `to:${address} subject:${fragment === 'activation' ? 'Activez' : 'Réinitialisez'}`);
  let link;
  await expect.poll(async () => {
    const response = await request.get(url.href);
    if (!response.ok()) return false;
    link = (await response.text()).split(/\s+/).find(value => value.includes(`#${fragment}/`));
    return Boolean(link && link !== differentFrom);
  }, { timeout: 15000 }).toBe(true);
  return link;
}

async function complete(page, link, password, button, heading) {
  await page.goto(link);
  await page.getByLabel('Nouveau mot de passe', { exact: true }).fill(password);
  await page.getByLabel('Confirmer le mot de passe', { exact: true }).fill(password);
  await page.getByRole('button', { name: button }).click();
  await expect(page.getByRole('heading', { name: heading })).toBeVisible();
  await page.getByRole('button', { name: 'Aller à la connexion' }).click();
  await expect(page.getByRole('heading', { name: 'Se connecter' })).toBeVisible();
}

async function findAccount(page, account) {
  const directory = page.getByRole('region', { name: 'Comptes du cabinet' });
  await directory.getByLabel('Rechercher').fill(account.email);
  await directory.getByRole('button', { name: 'Rechercher' }).click();
  await directory.getByRole('button', { name: new RegExp(account.email, 'i') }).click();
  return page.getByRole('complementary', { name: 'Fiche du compte' });
}

async function action(page, detail, label) {
  await detail.getByRole('button', { name: label }).click();
  await page.getByRole('dialog').getByRole('button', { name: label }).click();
}

test('invite, renvoie le lien et active un compte sans accès à W‑02', async ({ page, browser, request }) => {
  const account = fixtureAccount();
  await admin(page);
  await invite(page, account);
  const obsolete = await mailLink(request, account.email, 'activation');
  const detail = await findAccount(page, account);
  await expect(detail.getByText('Invitation en attente')).toBeVisible();
  await action(page, detail, 'Renvoyer l’invitation');
  const current = await mailLink(request, account.email, 'activation', obsolete);

  const recipient = await browser.newPage();
  await recipient.goto(obsolete);
  await recipient.getByLabel('Nouveau mot de passe', { exact: true }).fill(initialPassword);
  await recipient.getByLabel('Confirmer le mot de passe', { exact: true }).fill(initialPassword);
  await recipient.getByRole('button', { name: 'Activer mon compte' }).click();
  await expect(recipient.getByRole('alert')).toContainText('Ce lien est invalide ou expiré');

  await complete(recipient, current, initialPassword, 'Activer mon compte', 'Compte activé');
  await signIn(recipient, account.email, initialPassword);
  await expect(recipient.getByRole('button', { name: 'Administrer les comptes' })).toHaveCount(0);
  await recipient.goto('/admin/comptes');
  await expect(recipient.getByRole('heading', { name: 'Accès réservé' })).toBeVisible();
  await recipient.close();
});

test('modifie le rôle puis désactive et réactive un compte', async ({ page, browser, request }) => {
  const account = fixtureAccount();
  await admin(page);
  await invite(page, account);
  const recipient = await browser.newPage();
  await complete(recipient, await mailLink(request, account.email, 'activation'), initialPassword, 'Activer mon compte', 'Compte activé');
  const detail = await findAccount(page, account);
  await detail.getByRole('button', { name: 'Modifier le compte' }).click();
  await page.getByRole('dialog').getByLabel('Rôle').selectOption('sales_manager');
  await page.getByRole('dialog').getByRole('button', { name: 'Enregistrer' }).click();
  await expect(detail.getByText('Responsable commercial')).toBeVisible();
  await action(page, detail, 'Désactiver le compte');
  await expect(detail.getByText('Désactivé', { exact: true })).toBeVisible();
  await action(page, detail, 'Réactiver le compte');
  await expect(detail.getByText('Actif', { exact: true })).toBeVisible();
  await recipient.close();
});

test('déverrouille un compte puis renouvelle son mot de passe par e-mail', async ({ page, browser, request }) => {
  test.setTimeout(55000);
  const account = fixtureAccount();
  await admin(page);
  await invite(page, account);
  const recipient = await browser.newPage();
  await complete(recipient, await mailLink(request, account.email, 'activation'), initialPassword, 'Activer mon compte', 'Compte activé');

  await recipient.goto('/');
  await recipient.getByRole('textbox', { name: 'Adresse e-mail' }).fill(account.email);
  await recipient.getByLabel('Mot de passe', { exact: true }).fill('Mot de passe incorrect');
  for (let i = 0; i < 5; i++) {
    const loginResponse = recipient.waitForResponse(response => response.url().endsWith('/auth/login'));
    await recipient.getByRole('button', { name: 'Se connecter' }).click();
    expect((await loginResponse).status()).toBe(401);
  }

  const detail = await findAccount(page, account);
  await expect(detail.getByText('Verrouillé', { exact: true })).toBeVisible();
  await action(page, detail, 'Déverrouiller le compte');
  await expect(detail.getByText('Actif', { exact: true })).toBeVisible();
  await action(page, detail, 'Réinitialiser le mot de passe');
  await complete(recipient, await mailLink(request, account.email, 'reinitialisation'), newPassword,
    'Enregistrer le mot de passe', 'Mot de passe modifié');
  await signIn(recipient, account.email, newPassword);
  await recipient.close();
});

test('protège le dernier administrateur et garde le registre lisible sur mobile', async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await admin(page);
  const directory = page.getByRole('region', { name: 'Comptes du cabinet' });
  await directory.getByLabel('Rechercher').fill(process.env.ACC_ADMIN_EMAIL);
  await directory.getByRole('button', { name: 'Rechercher' }).click();
  await directory.getByRole('button', { name: new RegExp(process.env.ACC_ADMIN_EMAIL, 'i') }).click();
  const detail = page.getByRole('complementary', { name: 'Fiche du compte' });
  await action(page, detail, 'Désactiver le compte');
  await expect(page.getByRole('dialog').getByRole('alert')).toContainText('Le dernier administrateur actif');
  await page.keyboard.press('Escape');
  await expect(page.getByRole('dialog')).not.toBeVisible();

  await directory.getByLabel('Rechercher').fill('aucun-compte-' + randomUUID());
  await directory.getByRole('button', { name: 'Rechercher' }).click();
  await expect(page.getByText('Aucun compte ne correspond à ces filtres.')).toBeVisible();
  await directory.getByRole('button', { name: 'Effacer les filtres' }).click();
  await expect(page.getByText('Aucun compte ne correspond à ces filtres.')).not.toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(390);
});

test('recharge directement la route d’administration en conservant les filtres et la pagination', async ({ page }) => {
  await page.goto('/admin?statut=ACTIVE');
  await expect(page).toHaveURL(/\/admin\/comptes\?statut=ACTIVE$/);
  await expect(page.getByRole('heading', { name: 'Se connecter' })).toBeVisible();
  await page.getByRole('textbox', { name: 'Adresse e-mail' }).fill(process.env.ACC_ADMIN_EMAIL);
  await page.getByLabel('Mot de passe', { exact: true }).fill(process.env.ACC_ADMIN_PASSWORD);
  await page.getByRole('button', { name: 'Se connecter' }).click();

  const directory = page.getByRole('region', { name: 'Comptes du cabinet' });
  await expect(directory.getByLabel('Statut')).toHaveValue('ACTIVE');
  const firstAccount = directory.getByRole('row').nth(1).getByRole('button');
  await expect(firstAccount).toBeVisible();
  const previous = await firstAccount.textContent();
  if (!previous) throw new Error('Le premier compte de la page doit avoir un libellé.');
  await directory.getByRole('button', { name: 'Suivante' }).click();
  await expect(page).toHaveURL(/page=2/);
  await expect(directory.getByText(/Page 2 sur/)).toBeVisible();
  await expect(firstAccount).not.toHaveText(previous);

  await page.reload();
  await expect(page).toHaveURL(/statut=ACTIVE&page=2$/);
  await expect(directory.getByLabel('Statut')).toHaveValue('ACTIVE');
  await expect(directory.getByText(/Page 2 sur/)).toBeVisible();
  await page.goBack();
  await expect(page).toHaveURL(/\/admin\/comptes\?statut=ACTIVE$/);
  await expect(directory.getByText(/Page 1 sur/)).toBeVisible();
  await expect(firstAccount).toHaveText(previous);

  await page.setViewportSize({ width: 390, height: 844 });
  const pagination = directory.getByRole('navigation', { name: 'Pagination des comptes' });
  const previousButton = await pagination.getByRole('button', { name: 'Précédente' }).boundingBox();
  const nextButton = await pagination.getByRole('button', { name: 'Suivante' }).boundingBox();
  expect(previousButton).not.toBeNull();
  expect(nextButton?.y).toBe(previousButton?.y);
});


test('le registre et la fenêtre d’invitation passent les contrôles d’accessibilité', async ({ page }) => {
  await admin(page);
  await expect(page.getByRole('region', { name: 'Comptes du cabinet' }).getByRole('row').nth(1)).toBeVisible();
  const scan = () => new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa']).analyze();
  const registry = await scan();
  expect(registry.violations.map(({ id }) => id)).toEqual([]);

  await page.getByRole('button', { name: 'Inviter un utilisateur' }).click();
  await expect(page.getByRole('dialog')).toBeVisible();
  const dialog = await scan();
  expect(dialog.violations.map(({ id }) => id)).toEqual([]);
});
