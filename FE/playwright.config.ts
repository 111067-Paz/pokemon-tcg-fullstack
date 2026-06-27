  import { defineConfig, devices } from '@playwright/test';

/**
 * Runs against a real, already-running backend + frontend (no mocks):
 *   1. BE: mvn spring-boot:run (port 8080)
 *   2. FE: ng serve (port 4200, proxies /api and /ws to 8080)
 * Then: npx playwright test
 */
export default defineConfig({
  testDir: './e2e',
  timeout: 60_000,
  expect: {
    timeout: 10_000
  },
  fullyParallel: false,
  retries: 0,
  reporter: 'list',
  use: {
    baseURL: 'http://localhost:4200',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure'
  },
  projects: [
    {
      name: 'chromium',
      use: { ...devices['Desktop Chrome'] }
    }
  ]
});
