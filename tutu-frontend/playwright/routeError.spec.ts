import { expect, Page, Route, test } from '@playwright/test';

import { mockInit, mockUser } from '@/playwright/mocks';

// Claude Codea käytetty testipohjan generoimiseen

test.beforeEach(async ({ page }) => {
  await mockInit(page);
  await mockUser(page);
});

const mockSessionVirhe = async (page: Page) => {
  // Session-kysely heittää virheen (throwOnError) kohti juuren errorElementtiä
  await page.route('**/tutu-backend/api/session', async (route: Route) => {
    await route.fulfill({
      status: 500,
      contentType: 'application/json',
      body: JSON.stringify({ error: 'Internal Server Error' }),
    });
  });
};

test('Odottamaton virhe näyttää RouteError-sivun polulla /', async ({
  page,
}) => {
  await mockSessionVirhe(page);
  await page.goto('/tutu-frontend/');
  await expect(
    page.getByText('Odottamaton virhe sivulla /', { exact: true }),
  ).toBeVisible({ timeout: 60 * 1000 });
});

test('Odottamaton virhe näyttää RouteError-sivun myös alisivulla', async ({
  page,
}) => {
  await mockSessionVirhe(page);
  await page.goto('/tutu-frontend/tilastot');
  await expect(
    page.getByText('Odottamaton virhe sivulla /tilastot'),
  ).toBeVisible({ timeout: 60 * 1000 });
});
