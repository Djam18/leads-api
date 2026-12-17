import { AxeBuilder } from '@axe-core/playwright';
import { expect, test } from '@playwright/test';
import { randomInt, randomUUID } from 'node:crypto';
import { readFile } from 'node:fs/promises';

async function openRegister(page) {
  await page.goto('/prospects');
  await page.getByRole('textbox', { name: 'Adresse e-mail' }).fill(process.env.ACC_ADMIN_EMAIL);
  await page.getByLabel('Mot de passe', { exact: true }).fill(process.env.ACC_ADMIN_PASSWORD);
  await page.getByRole('button', { name: 'Se connecter' }).click();
  await expect(page.getByRole('heading', { name: 'Prospects', exact: true })).toBeVisible();
}

async function selectOwner(page) {
  const select = page.getByRole('combobox', { name: 'Gestionnaire', exact: true });
  await expect(select.locator('option').nth(1)).toBeAttached();
  await select.selectOption({ index: 1 });
}

async function fill(page, name, phone, email) {
  await page.getByLabel('Nom complet').fill(name);
  await page.getByLabel('Téléphone').fill(phone);
  await page.getByLabel('Adresse e-mail').fill(email);
  await page.getByRole('combobox', { name: 'Branche', exact: true }).selectOption('motor');
  await selectOwner(page);
}

test('crée et modifie une fiche puis ajoute une note persistante', async ({ page }) => {
  const name = `Camille ${randomUUID().slice(0, 8)}`;
  const email = `${randomUUID()}@acc.test`;
  await openRegister(page);
  await page.getByRole('link', { name: 'Nouveau prospect' }).click();
  await fill(page, name, `01${randomInt(10000000, 80000000)}`, email);
  await page.getByRole('button', { name: 'Enregistrer le prospect' }).click();
  await expect(page.getByRole('heading', { name })).toBeVisible();
  await expect(page.getByText('Fiche créée')).toBeVisible();

  await page.getByRole('button', { name: 'Modifier la fiche' }).click();
  await page.getByLabel('Entreprise').fill('Atelier Adjani');
  await page.getByRole('button', { name: 'Enregistrer le prospect' }).click();
  await expect(page.getByText('Atelier Adjani')).toBeVisible();
  await page.getByLabel('Ajouter une note').fill('Rappeler le contact la semaine prochaine.');
  await expect(page.getByLabel('Cette note ne contient aucune donnée médicale.')).toHaveCount(0);
  const savedNote = page.waitForResponse(response => /\/prospects\/[^/]+\/notes$/.test(response.url())
    && response.request().method() === 'POST');
  await page.getByRole('button', { name: 'Enregistrer la note' }).click();
  expect((await savedNote).status()).toBe(204);
  const historyNote = page.getByRole('listitem').filter({ hasText: 'Rappeler le contact la semaine prochaine.' });
  await expect(historyNote).toBeVisible();
  await page.reload();
  await expect(historyNote).toBeVisible();
});

test('signale les doublons et exige une dérogation explicite', async ({ page }) => {
  const name = `Élias ${randomUUID().slice(0, 8)}`;
  const phone = `01${randomInt(10000000, 80000000)}`;
  const email = `${randomUUID()}@acc.test`;
  await openRegister(page);
  await page.getByRole('link', { name: 'Nouveau prospect' }).click();
  await fill(page, name, phone, email);
  await page.getByRole('button', { name: 'Enregistrer le prospect' }).click();
  await expect(page.getByRole('heading', { name })).toBeVisible();
  await page.getByRole('link', { name: 'Registre des prospects' }).click();
  await page.getByRole('link', { name: 'Nouveau prospect' }).click();
  await fill(page, 'Contact du même foyer', phone, `${randomUUID()}@acc.test`);
  await page.getByRole('button', { name: 'Enregistrer le prospect' }).click();
  await expect(page.getByRole('link', { name })).toBeVisible();
  await page.getByLabel('Motif de la dérogation').fill('Numéro partagé par deux personnes du foyer');
  await page.getByLabel('Je confirme la dérogation').check();
  await page.getByRole('button', { name: 'Enregistrer le prospect' }).click();
  await expect(page.getByRole('heading', { name: 'Contact du même foyer' })).toBeVisible();
});

test('garde page et connexion au rechargement et contrôle le rendu mobile', async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await openRegister(page);
  await page.getByRole('button', { name: 'Suivante' }).click();
  await expect(page.getByText(/Page 2 sur/)).toBeVisible();
  await page.reload();
  await expect(page.getByText(/Page 2 sur/)).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(390);
  const audit = await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa']).analyze();
  expect(audit.violations.map(item => item.id)).toEqual([]);
});

test('attribue, exporte et archive une fiche depuis le registre', async ({ page }) => {
  const name = `Salomé ${randomUUID().slice(0, 8)}`;
  await openRegister(page);
  await page.getByRole('link', { name: 'Nouveau prospect' }).click();
  await fill(page, name, `01${randomInt(10000000, 80000000)}`, `${randomUUID()}@acc.test`);
  await page.getByRole('button', { name: 'Enregistrer le prospect' }).click();
  await expect(page.getByRole('heading', { name })).toBeVisible();
  await page.getByRole('button', { name: 'Attribuer le dossier' }).click();
  const assistant = page.getByRole('combobox', { name: 'Assistant affecté' });
  await expect(assistant.locator('option').nth(1)).toBeAttached();
  await assistant.selectOption({ index: 1 });
  await page.getByRole('button', { name: 'Enregistrer l’attribution' }).click();
  await expect(page.getByText('Attribution modifiée')).toBeVisible();

  await page.getByRole('link', { name: 'Registre des prospects' }).click();
  await page.getByRole('searchbox').fill(name);
  await page.getByRole('button', { name: 'Rechercher', exact: true }).click();
  await expect(page.getByRole('link', { name })).toBeVisible();
  const submitted = page.waitForResponse(response => response.url().endsWith('/prospects/exports')
    && response.request().method() === 'POST');
  await page.getByRole('button', { name: /Exporter en CSV|Nouveau CSV/ }).click();
  expect((await submitted).status()).toBe(202);
  await page.reload();
  const downloadLink = page.getByRole('link', { name: 'Télécharger le CSV' });
  await expect(downloadLink).toBeVisible({ timeout: 15_000 });
  const downloadPromise = page.waitForEvent('download');
  await downloadLink.click();
  const download = await downloadPromise;
  expect(await readFile(await download.path(), 'utf8')).toContain(name);
  await page.getByRole('link', { name }).click();
  await page.getByRole('button', { name: 'Archiver', exact: true }).click();
  await page.getByRole('button', { name: 'Confirmer l’archivage' }).click();
  await expect(page.getByText('Aucun prospect ne correspond à ces filtres.')).toBeVisible();
});

test('propose la dernière page disponible après un lien de pagination périmé', async ({ page }) => {
  await openRegister(page);
  await page.goto('/prospects?page=999');
  await expect(page.getByText('Cette page est hors du registre.')).toBeVisible();
  await page.getByRole('button', { name: 'Dernière page disponible' }).click();
  await expect(page.getByText(/Page (\d+) sur \1$/)).toBeVisible();
});

test('ouvre le pipeline au clavier et conserve la vue des retards au rechargement', async ({ page }) => {
  await openRegister(page);
  await page.getByRole('link', { name: 'Pipeline', exact: true }).focus();
  await page.keyboard.press('Enter');
  await expect(page.getByRole('heading', { name: 'Pipeline commercial' })).toBeVisible();
  await page.getByRole('link', { name: 'Retards', exact: true }).click();
  await page.reload();
  await expect(page.getByRole('heading', { name: 'Relances en retard' })).toBeVisible();
  await expect(page.getByText('Confirmer le besoin')).toBeVisible();
});

test('crée un brouillon depuis un prospect et retrouve sa validité après rechargement', async ({ page }) => {
  await openRegister(page);
  await page.getByRole('row').nth(1).getByRole('link').click();
  const panel = page.getByRole('region', { name: 'Brouillons de devis' });
  await panel.getByRole('button', { name: 'Créer un brouillon' }).click();
  const number = panel.getByText(/^QT\d{4}-\d{4}$/).first();
  await expect(number).toBeVisible();
  const draftNumber = await number.textContent();
  await page.reload();
  await expect(panel.getByText(draftNumber, { exact: true })).toBeVisible();
  await expect(panel.getByLabel('Valable jusqu’au').first()).not.toHaveValue('');
});
