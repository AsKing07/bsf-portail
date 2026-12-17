import { defineConfig } from '@playwright/test';

/**
 * Tests de bout en bout de la connexion (BSF-10). Prérequis : bsf-auth lancé sur http://localhost:9000
 * avec la variable BSF_DEV_PASSWORD, la même que dans le terminal qui lance ces tests.
 * Playwright démarre lui-même le Portail (4200) et le client témoin passeport-dev (4201).
 */
export default defineConfig({
  testDir: './e2e',
  testMatch: '**/*.e2e.ts',
  fullyParallel: false,
  workers: 1,
  retries: 0,
  reporter: [['list']],
  use: {
    locale: 'fr-FR',
    trace: 'retain-on-failure',
    launchOptions: {
      // Navigateur déjà installé (CI, poste sans `npx playwright install`) : chemin par variable.
      executablePath: process.env['PLAYWRIGHT_CHROMIUM_EXECUTABLE'] || undefined,
      args: (process.env['PLAYWRIGHT_CHROMIUM_ARGS'] ?? '').split(' ').filter(Boolean),
    },
  },
  webServer: [
    {
      command: 'npx ng serve --port 4200',
      url: 'http://localhost:4200',
      reuseExistingServer: true,
      timeout: 120_000,
    },
    {
      command: 'node e2e/serve-client-temoin.mjs',
      url: 'http://localhost:4201',
      reuseExistingServer: true,
    },
  ],
});
