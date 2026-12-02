import { test, expect } from '@playwright/test'

test('loads the integrated administrative frontend', async ({ page }) => {
  await page.goto('/')
  await expect(page.getByRole('heading', { name: 'Panel administrativo' })).toBeVisible()
  await expect(page.getByText('Cuentas activas')).toBeVisible()
  await page.getByRole('button', { name: 'Clientes' }).click()
  await expect(page.getByRole('heading', { name: 'Gestión de clientes' })).toBeVisible()
})
