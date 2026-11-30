import { expect, test } from '@playwright/test';

import { apSisalto } from '@/playwright/fixtures/perustelu1/_perusteluApSisalto';
import { clickSaveAndWaitForPUT } from '@/playwright/helpers/saveHelpers';
import { mockAll, mockGetAndPut } from '@/playwright/mocks';

test.beforeEach(mockAll);

test('IMI-Pyynnön kentät toimivat oikein', async ({ page }) => {
  mockGetAndPut(page, '**/tutu-backend/api/perustelu/*', {
    id: 'mock-perustelu-id',
    hakemusId: 'mock-hakemus-id',
    uoRoSisalto: {},
    apSisalto: {
      ...apSisalto,
      imiPyynto: {
        imiPyyntoNumero: null,
        imiPyyntoLahetetty: null,
        imiPyyntoVastattu: null,
      },
    },
  });

  await page.goto('/tutu-frontend/hakemus/ap-perustelu-oid/perustelu/ap/');

  await expect(page.getByTestId('imiPyyntoNumero-input')).toBeVisible();
  await expect(page.getByTestId('imiPyyntoLahetetty-calendar')).toBeVisible();
  await expect(page.getByTestId('imiPyyntoVastattu-calendar')).toBeVisible();

  const numeroInput = page
    .getByTestId('imiPyyntoNumero-input')
    .locator('input');
  await expect(numeroInput).toBeVisible();
  await numeroInput.fill('123456');

  let request = await clickSaveAndWaitForPUT(page, '/perustelu/');
  expect(request.postDataJSON()).toHaveProperty(
    'apSisalto.imiPyynto.imiPyyntoNumero',
    '123456',
  );

  const lahetettyCalendar = page
    .getByTestId('imiPyyntoLahetetty-calendar')
    .locator('input');
  await expect(lahetettyCalendar).toBeVisible();
  await lahetettyCalendar.click();
  const prevLahetetty = await lahetettyCalendar.inputValue();
  const day26CurrentMonth =
    '.react-datepicker__day--026:not(.react-datepicker__day--outside-month)';
  await page.locator(day26CurrentMonth).click();
  await expect(page.locator('.react-datepicker')).toBeHidden();
  await expect
    .poll(async () => lahetettyCalendar.inputValue())
    .not.toBe(prevLahetetty);
  await expect(lahetettyCalendar).toHaveValue(/^26\.\d{2}\.\d{4}$/);

  request = await clickSaveAndWaitForPUT(page, '/perustelu/');
  let now = new Date();
  let expectedDatePrefix = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-25T`;
  expect(request.postDataJSON().apSisalto.imiPyynto.imiPyyntoLahetetty).toMatch(
    new RegExp(`^${expectedDatePrefix}\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?Z$`),
  );

  const vastattyCalendar = page
    .getByTestId('imiPyyntoVastattu-calendar')
    .locator('input');
  await expect(vastattyCalendar).toBeVisible();
  await vastattyCalendar.click();
  const prevVastattu = await vastattyCalendar.inputValue();
  await page.locator(day26CurrentMonth).click();
  await expect(page.locator('.react-datepicker')).toBeHidden();
  await expect
    .poll(async () => vastattyCalendar.inputValue())
    .not.toBe(prevVastattu);
  await expect(vastattyCalendar).toHaveValue(/^26\.\d{2}\.\d{4}$/);

  request = await clickSaveAndWaitForPUT(page, '/perustelu/');
  now = new Date();
  expectedDatePrefix = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-25T`;
  expect(request.postDataJSON().apSisalto.imiPyynto.imiPyyntoVastattu).toMatch(
    new RegExp(`^${expectedDatePrefix}\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?Z$`),
  );
});
