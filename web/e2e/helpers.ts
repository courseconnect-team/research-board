import { expect, Locator, Page } from '@playwright/test';
import { ADMIN_EMAIL, API_URL, EMULATOR_URL } from '../playwright.config';

export const PASSWORD = 'secret123';

const unique = () => Math.random().toString(36).slice(2, 8);
export const uniqueEmail = (prefix: string) => `${prefix}-${unique()}@test.edu`;

async function emulator(path: string, body: unknown, owner = false) {
  const res = await fetch(`${EMULATOR_URL}/identitytoolkit.googleapis.com/v1/${path}?key=fake-api-key`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(owner ? { Authorization: 'Bearer owner' } : {}),
    },
    body: JSON.stringify(body),
  });
  return { ok: res.ok, json: (await res.json()) as Record<string, any> };
}

/**
 * The bootstrap admin: an emulator account with a *verified* email (the API
 * only promotes verified addresses). Returns a fresh ID token.
 */
export async function adminToken(): Promise<string> {
  let res = await emulator('accounts:signInWithPassword', {
    email: ADMIN_EMAIL,
    password: PASSWORD,
    returnSecureToken: true,
  });
  if (!res.ok) {
    res = await emulator('accounts:signUp', { email: ADMIN_EMAIL, password: PASSWORD, returnSecureToken: true });
    expect(res.ok, JSON.stringify(res.json)).toBeTruthy();
  }
  if (!res.json.emailVerified) {
    await emulator('accounts:update', { localId: res.json.localId, emailVerified: true }, true);
    res = await emulator('accounts:signInWithPassword', {
      email: ADMIN_EMAIL,
      password: PASSWORD,
      returnSecureToken: true,
    });
  }
  return res.json.idToken as string;
}

export async function api(token: string, path: string, init: RequestInit = {}) {
  const res = await fetch(`${API_URL}${path}`, {
    ...init,
    headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json', ...init.headers },
  });
  const text = await res.text();
  return { status: res.status, body: text ? JSON.parse(text) : undefined };
}

/** Posts a listing as the admin, straight through the API. */
export async function createListingViaApi(title: string): Promise<string> {
  const token = await adminToken();
  const deadline = new Date(Date.now() + 30 * 86_400_000).toISOString().slice(0, 10);
  const res = await api(token, '/listings', {
    method: 'POST',
    body: JSON.stringify({
      title,
      description: 'Help build a robot that sorts lab samples.',
      departmentId: 'cise',
      natureOfJob: 'Research Assistant',
      compensation: '3 credits',
      facultyContact: 'Dr. Admin',
      applicationDeadline: deadline,
      hoursPerWeek: '10',
      terms: ['Fall 2027'],
      studentLevels: ['Junior', 'Senior'],
      facultyMemberEmails: [],
    }),
  });
  expect(res.status, JSON.stringify(res.body)).toBe(201);
  return res.body.id as string;
}

/**
 * Picks an option in an MUI select by its label. Pass `within` (e.g. the open
 * dialog) when the page behind has a field with the same label.
 */
export async function selectOption(page: Page, label: string, option: string | RegExp, within?: Locator) {
  await (within ?? page).getByLabel(label, { exact: true }).click();
  // The option list is a popover attached to <body>, outside any dialog.
  await page.getByRole('option', { name: option }).click();
}

export async function signUpViaUi(
  page: Page,
  user: { email: string; firstName: string; lastName: string; faculty?: { department: string; title: string } }
) {
  await page.goto('/signup');
  if (user.faculty) await page.getByRole('button', { name: "I'm faculty" }).click();
  await page.getByLabel('First name').fill(user.firstName);
  await page.getByLabel('Last name').fill(user.lastName);
  await page.getByLabel('Email').fill(user.email);
  await page.getByLabel('Password').fill(PASSWORD);
  if (user.faculty) {
    await selectOption(page, 'Department', new RegExp(`^${user.faculty.department} ·`));
    await page.getByLabel('Title', { exact: true }).fill(user.faculty.title);
    await page.getByRole('button', { name: 'Create account and request access' }).click();
  } else {
    await page.getByRole('button', { name: 'Create account', exact: true }).click();
  }
  await expect(page.getByRole('heading', { name: 'Research positions' })).toBeVisible();
}

export async function signInViaUi(page: Page, email: string) {
  await page.goto('/signin');
  await page.getByLabel('Email').fill(email);
  await page.getByLabel('Password').fill(PASSWORD);
  await page.getByRole('button', { name: 'Sign in', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Research positions' })).toBeVisible();
}

/** A listing card, found by its exact title. */
export function card(page: Page, title: string) {
  return page.locator('.MuiCard-root').filter({ has: page.getByRole('heading', { name: title, exact: true }) });
}

export async function fillApplication(page: Page) {
  const dialog = page.getByRole('dialog');
  await dialog.getByLabel('Phone').fill('352-555-1234');
  await selectOption(page, 'Department', 'CISE', dialog);
  await dialog.getByLabel('Degree').fill('BS Computer Science');
  await dialog.getByLabel('GPA').fill('3.7');
  await dialog.getByLabel('Graduation date').fill('2028-05-01');
  await dialog.getByLabel('Weekly hours').fill('12');
  await dialog.getByLabel('Resume URL').fill('https://example.com/resume.pdf');
  await dialog.getByLabel('Qualifications').fill('I built a line-following robot.');
}
