import { APIRequestContext, Locator, Page, expect } from '@playwright/test'

export const ADMIN_USER = process.env.E2E_ADMIN_USER ?? 'admin'
export const ADMIN_PASSWORD = process.env.E2E_ADMIN_PASSWORD ?? ''
export const PASSWORD = 'E2ePassw0rd#1'

export function uniq(prefix: string): string {
  return `${prefix}${Date.now().toString(36)}${Math.floor(Math.random() * 1000)}`
}

export async function apiToken(request: APIRequestContext, username: string, password: string): Promise<string> {
  const res = await request.post('/api/v1/auth/login', { data: { username, password } })
  expect(res.ok()).toBeTruthy()
  return (await res.json()).accessToken
}

export async function createUserViaApi(request: APIRequestContext, roles: string[]): Promise<string> {
  const token = await apiToken(request, ADMIN_USER, ADMIN_PASSWORD)
  const username = uniq('e2e')
  const res = await request.post('/api/v1/users', {
    headers: { Authorization: `Bearer ${token}` },
    data: { username, password: PASSWORD, fullName: `E2E ${username}`, roles }
  })
  expect(res.status()).toBe(201)
  return username
}

export async function login(page: Page, username: string, password: string) {
  await page.goto('/login')
  await page.getByLabel('Username').fill(username)
  await page.getByLabel('Password').fill(password)
  await page.getByRole('button', { name: 'Sign in' }).click()
}

export async function loginOk(page: Page, username: string, password: string) {
  await login(page, username, password)
  await expect(page).not.toHaveURL(/\/login/)
}

export async function pickOption(scope: Locator, label: string, option: string) {
  await scope.locator('.el-form-item', { hasText: label }).locator('.el-select').click()
  await scope.page().getByRole('option', { name: option, exact: true }).click()
}
