import { Page, expect, test } from '@playwright/test';

/**
 * BSF-10 — se connecter une fois, accéder au Portail et au Passeport.
 * Comptes fictifs de bsf-auth (mêmes UUID que les exemples du contrat).
 */
const BSF_AUTH = 'http://localhost:9000';
const PORTAIL = 'http://localhost:4200';
const TEMOIN = 'http://localhost:4201';
const PASSWORD = process.env['BSF_DEV_PASSWORD'] ?? '';
const ALICE = { email: 'alice.martin@exemple.test', id: '0b6f1c2a-4d3e-4f5a-8b6c-7d8e9f0a1b2c' };

test.beforeAll(async ({ request }) => {
  expect(PASSWORD, 'Définir BSF_DEV_PASSWORD, la même valeur que pour lancer bsf-auth').not.toBe(
    '',
  );
  const discovery = await request
    .get(`${BSF_AUTH}/.well-known/openid-configuration`)
    .catch(() => null);
  expect(discovery?.ok(), 'bsf-auth doit tourner sur http://localhost:9000').toBe(true);
});

async function seConnecter(page: Page, email: string, password = PASSWORD) {
  await expect(page).toHaveURL(`${BSF_AUTH}/login`);
  await page.getByLabel('Adresse e-mail').fill(email);
  await page.getByLabel('Mot de passe', { exact: true }).fill(password);
  await page.getByRole('button', { name: 'Se connecter' }).click();
}

test('le Portail renvoie vers bsf-auth, puis revient connecté', async ({ page }) => {
  await page.goto(PORTAIL);
  await expect(
    page.getByText('Vous avez été redirigé depuis le Portail B-School Factory.'),
  ).toBeVisible();
  await seConnecter(page, ALICE.email);

  await expect(page).toHaveURL(`${PORTAIL}/`);
  await expect(page.getByRole('heading', { name: 'Bonjour Alice' })).toBeVisible();
  await expect(page.locator('.bandeau')).toContainText('Alice Martin — Alternant');
  await expect(page.locator('.utilisateur')).toContainText('Alice Martin');
  // Jeton en sessionStorage, jamais en localStorage.
  expect(await page.evaluate(() => sessionStorage.getItem('access_token'))).toBeTruthy();
  expect(await page.evaluate(() => localStorage.getItem('access_token'))).toBeNull();
});

test('connexion unique : déjà connecté au Portail, le Passeport obtient son jeton sans page de connexion', async ({
  page,
}) => {
  await page.goto(PORTAIL);
  await seConnecter(page, ALICE.email);
  await expect(page.getByRole('heading', { name: 'Bonjour Alice' })).toBeVisible();

  const pagesDeConnexion: string[] = [];
  page.on('framenavigated', (frame) => {
    if (frame.url().startsWith(`${BSF_AUTH}/login`)) {
      pagesDeConnexion.push(frame.url());
    }
  });
  await page.goto(TEMOIN);
  await page.getByRole('button', { name: 'Se connecter avec bsf-auth' }).click();

  await expect(page.getByRole('status')).toHaveText('Jeton reçu.');
  expect(pagesDeConnexion, 'aucun passage par la page de connexion').toEqual([]);
  const claims = JSON.parse((await page.locator('#claims').textContent()) ?? '{}');
  expect(claims.sub).toBe(ALICE.id);
  expect(claims.email).toBe(ALICE.email);
  expect(claims.roles).toEqual(['ALTERNANT']);
  expect(claims.aud).toContain('passeport-dev');
});

test('témoin : un navigateur sans session passe par la page de connexion', async ({ page }) => {
  await page.goto(TEMOIN);
  await page.getByRole('button', { name: 'Se connecter avec bsf-auth' }).click();
  await expect(page).toHaveURL(`${BSF_AUTH}/login`);
  await expect(page.getByText('Vous avez été redirigé depuis le Passeport digital.')).toBeVisible();
});

test('des identifiants invalides donnent un message neutre, sans jeton', async ({ page }) => {
  await page.goto(PORTAIL);
  await seConnecter(page, ALICE.email, 'pas-le-bon-mot-de-passe');
  await expect(page.getByRole('alert')).toHaveText(
    'Adresse e-mail ou mot de passe incorrect. Vérifiez votre saisie et réessayez.',
  );
  await expect(page).toHaveURL(`${BSF_AUTH}/login?error`);
});

test('un compte désactivé ne reçoit aucun jeton', async ({ page }) => {
  await page.goto(PORTAIL);
  await seConnecter(page, 'bruno.petit@exemple.test');
  await expect(page.getByRole('heading', { name: 'Accès impossible' })).toBeVisible();
  await expect(page).toHaveURL(`${BSF_AUTH}/login?desactive`);
});

test('bsf-auth injoignable : le Portail le dit au lieu de rester bloqué', async ({ page }) => {
  // Le Portail lit l'adresse de bsf-auth dans config.json : on lui en sert une où rien n'écoute.
  await page.route('**/config.json', (route) =>
    route.fulfill({ json: { authIssuer: 'http://localhost:9', portailApi: 'http://localhost:9' } }),
  );
  await page.goto(PORTAIL);

  await expect(page).toHaveURL(`${PORTAIL}/service-indisponible`);
  await expect(
    page.getByRole('heading', { name: 'Service de connexion indisponible' }),
  ).toBeVisible();
  await expect(page.getByRole('button', { name: 'Réessayer' })).toBeVisible();
});
