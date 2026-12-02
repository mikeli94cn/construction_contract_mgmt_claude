import { test, expect } from '@playwright/test'
import { PASSWORD, createUserViaApi, loginOk, uniq } from './helpers'

test('project manager creates a project, adds a member and activates it', async ({ page, request }) => {
  const pm = await createUserViaApi(request, ['PROJECT_MANAGER'])
  const member = await createUserViaApi(request, ['VIEWER'])
  const code = uniq('PRJ').toUpperCase()

  await loginOk(page, pm, PASSWORD)
  await page.goto('/projects')
  await page.getByRole('button', { name: 'New project' }).click()
  const dialog = page.getByRole('dialog')
  await dialog.getByLabel('Code').fill(code)
  await dialog.getByLabel('Name').fill(`Project ${code}`)
  await dialog.getByRole('button', { name: 'Create' }).click()
  await expect(page).toHaveURL(/\/projects\/\d+/)
  await expect(page.getByText('PLANNING').first()).toBeVisible()

  await page.locator('.el-select').filter({ hasText: 'Select user' }).click()
  await page.getByRole('option', { name: new RegExp(member) }).click()
  await page.getByRole('button', { name: 'Add / update' }).click()
  await expect(page.getByRole('cell', { name: member })).toBeVisible()

  await page.getByRole('button', { name: 'ACTIVE', exact: true }).click()
  await page.getByRole('dialog').getByRole('button', { name: /confirm|ok/i }).click()
  await expect(page.getByRole('button', { name: 'COMPLETED' })).toBeVisible()
})
