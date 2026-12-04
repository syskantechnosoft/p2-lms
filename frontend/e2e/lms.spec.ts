import { test, expect } from '@playwright/test';

test.describe('Enterprise LMS End-to-End Flows', () => {
  test('Public home page and Swagger OpenAPI UI are accessible', async ({ page, request }) => {
    await page.goto('/');
    await expect(page.getByText('Enterprise Learning Management System')).toBeVisible();
    await expect(page.getByText('SPRING-401')).toBeVisible();

    const openApiRes = await request.get('http://127.0.0.1:8080/v3/api-docs');
    expect(openApiRes.ok()).toBeTruthy();
    const openApiJson = await openApiRes.json();
    expect(openApiJson.info.title).toBe('Enterprise LMS API');
  });

  test('Admin login, User Management, Administration settings & audit logs', async ({ page }) => {
    await page.goto('/login');
    await page.getByRole('button', { name: 'Admin' }).click();
    await page.getByRole('button', { name: 'Sign In' }).click();

    await expect(page).toHaveURL(/\/dashboard/);
    await expect(page.getByText('Welcome back, Sarah Jenkins')).toBeVisible();

    // User Management
    await page.getByRole('link', { name: 'Users', exact: true }).click();
    await expect(page).toHaveURL(/\/users/);
    const uniqueUser = `e2e_${Date.now()}`;
    await page.getByPlaceholder('Username').fill(uniqueUser);
    await page.getByPlaceholder('Email').fill(`${uniqueUser}@lms.local`);
    await page.getByPlaceholder('Full Name').fill('Playwright User');
    await page.getByPlaceholder('Password').fill('Pass@1234');
    await page.getByRole('button', { name: 'Create User' }).click();
    await expect(page.getByText('User created')).toBeVisible();
    await expect(page.getByText(`${uniqueUser}@lms.local`)).toBeVisible();

    // Administration
    await page.getByRole('link', { name: 'Administration', exact: true }).click();
    await expect(page).toHaveURL(/\/admin/);
    await page.getByPlaceholder('Setting key (e.g. site.name)').fill('e2e.banner');
    await page.getByPlaceholder('Setting value').fill('Active');
    await page.getByRole('button', { name: 'Save Setting' }).click();
    await expect(page.getByText('System setting saved')).toBeVisible();
    await expect(page.getByText('Recent Audit Logs')).toBeVisible();

    await page.getByRole('button', { name: 'Sign Out' }).click();
    await expect(page).toHaveURL(/\/login/);
  });

  test('Trainer creates course + content, Learner enrolls, completes lesson, and takes quiz; RBAC enforced', async ({ page }) => {
    // Trainer flow
    await page.goto('/login');
    await page.getByRole('button', { name: 'Trainer' }).click();
    await page.getByRole('button', { name: 'Sign In' }).click();
    await expect(page).toHaveURL(/\/dashboard/);

    await page.getByRole('link', { name: 'Courses', exact: true }).click();
    const courseCode = `E2E-${Date.now().toString().slice(-4)}`;
    await page.getByRole('button', { name: '+ New Course' }).click();
    await page.getByLabel('Course Code').fill(courseCode);
    await page.getByLabel('Title').fill('Playwright E2E Course');
    await page.getByLabel('Description').fill('End to end verified Enterprise LMS course.');
    await page.getByRole('button', { name: 'Save Course' }).click();
    await expect(page.getByText('Course created successfully')).toBeVisible();

    // Open new course syllabus and add module + lesson
    const card = page.locator('.card', { hasText: courseCode });
    await card.getByRole('link', { name: 'Open Syllabus' }).click();
    await page.getByPlaceholder('Module title').fill('Module 1: E2E Setup');
    await page.getByRole('button', { name: 'Add Module' }).click();
    await expect(page.getByText('Module added')).toBeVisible();

    await page.getByPlaceholder('Lesson title').fill('Lesson 1: Browser Tests');
    await page.getByRole('button', { name: 'Add Lesson' }).click();
    await expect(page.getByText('Lesson added')).toBeVisible();

    await page.getByRole('button', { name: 'Sign Out' }).click();

    // Learner flow + RBAC check
    await page.getByRole('button', { name: 'Learner' }).click();
    await page.getByRole('button', { name: 'Sign In' }).click();
    await expect(page).toHaveURL(/\/dashboard/);

    // RBAC: Admin link not visible; navigating directly to /admin shows Access Denied
    await expect(page.getByRole('link', { name: 'Administration' })).toHaveCount(0);
    await page.goto('/admin');
    await expect(page.getByText('Access Denied')).toBeVisible();

    // Enroll in trainer's new course and complete lesson
    await page.getByRole('link', { name: 'Courses', exact: true }).click();
    const learnerCard = page.locator('.card', { hasText: courseCode });
    await learnerCard.getByRole('button', { name: 'Enroll' }).click();
    await expect(page.getByText('Enrolled in course successfully')).toBeVisible();

    await learnerCard.getByRole('link', { name: 'Open Syllabus' }).click();
    await page.getByRole('button', { name: 'Mark Complete' }).click();
    await expect(page.getByText('Progress updated: 100%')).toBeVisible();

    // Take seeded assessment
    await page.getByRole('link', { name: 'Assessments' }).click();
    await page.getByRole('button', { name: 'Start' }).first().click();
    await page.getByLabel(/B\. Authorization/).check();
    await page.getByLabel(/A\. @PreAuthorize/).check();
    await page.getByRole('button', { name: 'Submit Assessment' }).click();
    await expect(page.getByText(/100%/)).toBeVisible();
    await expect(page.getByText('PASSED').first()).toBeVisible();
  });
});
