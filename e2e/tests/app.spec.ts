import { test, expect } from '@playwright/test'
import { ADMIN_PASSWORD, ADMIN_USER, PASSWORD, createUserViaApi, login, loginOk, pickOption, uniq } from './helpers'

test.describe('authentication', () => {
  test('redirects anonymous users to login', async ({ page }) => {
    await page.goto('/partners')
    await expect(page).toHaveURL(/\/login/)
  })

  test('rejects bad credentials', async ({ page }) => {
    await login(page, ADMIN_USER, 'wrong-password')
    await expect(page).toHaveURL(/\/login/)
  })

  test('admin signs in', async ({ page }) => {
    await login(page, ADMIN_USER, ADMIN_PASSWORD)
    await expect(page).not.toHaveURL(/\/login/)
    await expect(page.getByRole('menuitem', { name: /Partners/i })).toBeVisible()
  })
})

test('admin creates a user through the UI and that user can sign in', async ({ page }) => {
  const username = uniq('ui')
  await loginOk(page, ADMIN_USER, ADMIN_PASSWORD)
  await page.goto('/users')
  await page.getByRole('button', { name: 'New user' }).click()
  const dialog = page.getByRole('dialog')
  await dialog.getByLabel('Username').fill(username)
  await dialog.getByLabel('Password (min 8)').fill(PASSWORD)
  await dialog.getByLabel('Full name').fill('UI Created')
  await pickOption(dialog, 'Roles', 'VIEWER')
  await page.keyboard.press('Escape')
  await dialog.getByRole('button', { name: 'Create' }).click()
  await expect(page.getByRole('cell', { name: username, exact: true })).toBeVisible()

  await page.evaluate(() => localStorage.clear())
  await login(page, username, PASSWORD)
  await expect(page).not.toHaveURL(/\/login/)
})

test('non-admin cannot open the users page', async ({ page, request }) => {
  const username = await createUserViaApi(request, ['VIEWER'])
  await login(page, username, PASSWORD)
  await expect(page).not.toHaveURL(/\/login/)
  await page.goto('/users')
  await expect(page).not.toHaveURL(/\/users$/)
})

test.describe('partners', () => {
  test('contract manager creates a partner, hits duplicate code, adds a bank account; admin blacklists', async ({ page, request }) => {
    const cm = await createUserViaApi(request, ['CONTRACT_MANAGER'])
    const code = uniq('P').toUpperCase()
    const name = `Partner ${code}`

    await loginOk(page, cm, PASSWORD)
    await page.goto('/partners')
    const create = async () => {
      await page.getByRole('button', { name: 'New partner' }).click()
      const dialog = page.getByRole('dialog')
      await dialog.getByLabel('Code').fill(code)
      await dialog.getByLabel('Name').fill(name)
      await pickOption(dialog, 'Type', 'CONTRACTOR')
      await dialog.getByRole('button', { name: 'Create' }).click()
    }
    await create()
    await expect(page).toHaveURL(/\/partners\/\d+/)

    await page.goto('/partners')
    await create()
    await expect(page.locator('.el-message--error')).toBeVisible()
    await page.keyboard.press('Escape')

    await page.goto('/partners')
    await page.getByPlaceholder('Search name or code').fill(code)
    await page.getByRole('button', { name: 'Search' }).click()
    await page.getByRole('cell', { name: name }).click()
    await expect(page).toHaveURL(/\/partners\/\d+/)
    const partnerUrl = page.url()

    await page.getByPlaceholder('Bank', { exact: true }).fill('E2E Bank')
    await page.getByPlaceholder('Account no.').fill('6222000011112222')
    await page.getByPlaceholder('Account name').fill(name)
    await page.getByRole('button', { name: 'Add', exact: true }).click()
    await expect(page.getByRole('cell', { name: '6222000011112222' })).toBeVisible()

    await page.evaluate(() => localStorage.clear())
    await loginOk(page, ADMIN_USER, ADMIN_PASSWORD)
    await page.goto(partnerUrl)
    await page.getByRole('button', { name: 'BLACKLISTED' }).click()
    await page.getByRole('dialog').getByRole('button', { name: /confirm|ok/i }).click()
    await expect(page.getByText('BLACKLISTED').first()).toBeVisible()
  })

  test('viewer has read-only partner access without bank accounts', async ({ page, request }) => {
    const viewer = await createUserViaApi(request, ['VIEWER'])
    await loginOk(page, viewer, PASSWORD)
    await page.goto('/partners')
    await expect(page.getByRole('button', { name: 'Search' })).toBeVisible()
    await expect(page.getByRole('button', { name: 'New partner' })).toHaveCount(0)

    const row = page.locator('.el-table__row').first()
    if (await row.count()) {
      await row.click()
      await expect(page).toHaveURL(/\/partners\/\d+/)
      await expect(page.getByText('Bank accounts')).toHaveCount(0)
      await expect(page.getByRole('button', { name: 'Save' })).toHaveCount(0)
    }
  })
})
