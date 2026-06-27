/** verifica in browser traseele esentiale ale aplicatiei folosind raspunsuri backend controlate */

import { expect, test } from '@playwright/test';

/**
 * pregateste raspunsuri stabile pentru API, astfel incat testele sa nu depinda de servicii externe
 *
 * @param page pagina Playwright pe care se configureaza raspunsurile simulate
 */
async function mockBackend(page: import('@playwright/test').Page) {
  await page.route('http://localhost:8080/api/animals**', async route => {
    if (route.request().method() === 'GET') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify([
          {
            id: 1,
            name: 'Rex',
            species: 'Dog',
            breed: 'German Shepherd',
            status: 'Available',
            age: 3,
            gender: 'Male',
            vaccinated: true,
            neutered: true,
            description: 'Friendly test animal'
          }
        ])
      });
      return;
    }

    await route.fulfill({ status: 204 });
  });

  await page.route('http://localhost:8080/api/auth/login', async route => {
    await route.fulfill({
      status: 401,
      contentType: 'application/json',
      body: JSON.stringify({ error: 'Invalid email or password' })
    });
  });

  await page.route('http://localhost:8080/api/ai/vet-chat/health', async route => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({ status: 'ok' })
    });
  });
}

test.beforeEach(async ({ page }) => {
  await mockBackend(page);
});

test('aplicatia porneste si afiseaza pagina principala', async ({ page }) => {
  await page.goto('/');

  await expect(page.locator('body')).toBeVisible();
  await expect(page.getByRole('heading', { name: /AnimalCare Platform/i })).toBeVisible();
});

test('navigarea login si register este disponibila', async ({ page }) => {
  await page.goto('/login');
  await expect(page.getByRole('heading', { name: /welcome back/i })).toBeVisible();
  await expect(page.getByPlaceholder('Email')).toBeVisible();

  await page.getByRole('link', { name: /register here/i }).click();
  await expect(page).toHaveURL(/\/register$/);
  await expect(page.getByRole('heading', { name: /create account/i })).toBeVisible();
});

test('login afiseaza eroare pentru date invalide', async ({ page }) => {
  await page.goto('/login');

  await page.getByPlaceholder('Email').fill('wrong@example.com');
  await page.getByPlaceholder('Password').fill('wrong-password');
  await page.getByRole('button', { name: /login/i }).click();

  await expect(page.locator('.error-message')).toContainText('Invalid email or password');
});

test('pagina de animale se incarca folosind raspuns mock-uit', async ({ page }) => {
  await page.goto('/animals');

  await expect(page.getByRole('heading', { name: /our animals/i })).toBeVisible();
  await expect(page.getByText('Rex')).toBeVisible();
  await expect(page.getByText(/1 animals found/i)).toBeVisible();
});

test('pagina Vet AI Chat se incarca pentru utilizator autentificat', async ({ page }) => {
  await page.addInitScript(() => {
    sessionStorage.setItem('jwtToken', 'test-token');
    sessionStorage.setItem(
      'currentUser',
      JSON.stringify({
        id: 1,
        username: 'doctor',
        email: 'doctor@example.com',
        role: 'VET'
      })
    );
  });

  await page.goto('/vet-ai-chat');

  await expect(page.getByText(/Dr\. AI/i)).toBeVisible();
  await expect(page.getByRole('button', { name: /consultul clinic/i })).toBeVisible();
});
