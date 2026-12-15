import { defineConfig, devices } from '@playwright/test';

/**
 * End-to-end tests against the whole stack: Firebase Auth emulator, the
 * Spring Boot API (emulator profile, throwaway Postgres) and the web app.
 * Locally, already-running servers are reused.
 */
export const PROJECT_ID = 'demo-research-board';
export const ADMIN_EMAIL = 'admin@test.edu';
export const API_URL = 'http://localhost:8080/api/v1';
export const EMULATOR_URL = 'http://127.0.0.1:9099';

const webEnv = [
  'NEXT_PUBLIC_FIREBASE_API_KEY=fake-api-key',
  'NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN=localhost',
  `NEXT_PUBLIC_FIREBASE_PROJECT_ID=${PROJECT_ID}`,
  'NEXT_PUBLIC_FIREBASE_APP_ID=demo',
  'NEXT_PUBLIC_FIREBASE_AUTH_EMULATOR_HOST=127.0.0.1:9099',
  `NEXT_PUBLIC_API_URL=${API_URL}`,
].join(' ');

export default defineConfig({
  testDir: './e2e',
  timeout: 60_000,
  expect: { timeout: 10_000 },
  fullyParallel: false,
  workers: 1,
  retries: process.env.CI ? 1 : 0,
  reporter: [['list'], ['html', { open: 'never' }]],
  use: {
    baseURL: 'http://localhost:3000',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
  },
  projects: [
    {
      name: 'chromium',
      // Locally use the installed Chrome; CI installs Playwright's Chromium.
      use: { ...devices['Desktop Chrome'], channel: process.env.CI ? undefined : 'chrome' },
    },
  ],
  webServer: [
    {
      command: `firebase emulators:start --only auth --project ${PROJECT_ID}`,
      cwd: '..',
      url: `${EMULATOR_URL}/`,
      reuseExistingServer: !process.env.CI,
      timeout: 120_000,
    },
    {
      command: `./gradlew bootTestRun --args='--spring.profiles.active=emulator'`,
      cwd: '../api',
      env: { FIREBASE_PROJECT_ID: PROJECT_ID, BOOTSTRAP_ADMIN_EMAIL: ADMIN_EMAIL },
      url: 'http://localhost:8080/actuator/health',
      reuseExistingServer: !process.env.CI,
      timeout: 240_000,
    },
    {
      command: `${webEnv} npm run dev -- -p 3000`,
      url: 'http://localhost:3000/signin',
      reuseExistingServer: !process.env.CI,
      timeout: 120_000,
    },
  ],
});
