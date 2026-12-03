import { test, expect } from '@playwright/test'

test('loads the integrated administrative frontend', async ({ page }) => {
  await page.goto('/')
  await expect(page.getByRole('heading', { name: 'Panel administrativo' })).toBeVisible()
  await expect(page.getByText('Cuentas activas')).toBeVisible()
  await page.getByRole('button', { name: 'Clientes' }).click()
  await expect(page.getByRole('heading', { name: 'Gestión de clientes' })).toBeVisible()
})

test('executes the complete financial acceptance circuit', async ({ page }) => {
  const suffix = Date.now().toString().slice(-8)
  const customerName = `Residual${suffix}`
  const customerEmail = `residual-${suffix}@example.test`
  await page.goto('/')
  await page.getByRole('button', { name: 'Clientes' }).click()
  await page.getByLabel('Número').fill(`99${suffix}`)
  await page.getByLabel('Nombres').fill(customerName)
  await page.getByLabel('Apellido').fill('User')
  await page.getByLabel('Correo').fill(customerEmail)
  await page.getByLabel('Fecha de nacimiento').fill('1990-01-01')
  const customerResponse = page.waitForResponse(response =>
    response.url().includes('/api/v1/customers') && response.request().method() === 'POST')
  await page.getByRole('button', { name: 'Registrar' }).click()
  expect((await customerResponse).status()).toBe(201)
  await expect(page.getByText(`${customerName} User`)).toBeVisible({ timeout: 15_000 })

  await page.getByRole('button', { name: 'Cuentas' }).click()
  await page.getByLabel('Titular').selectOption({ label: `${customerName} User` })
  await page.getByLabel('Tipo').selectOption('SAVINGS')
  const savingsResponse = page.waitForResponse(response =>
    response.url().includes('/api/v1/accounts') && response.request().method() === 'POST')
  await page.getByRole('button', { name: 'Crear cuenta' }).click()
  expect((await savingsResponse).status()).toBe(201)
  await expect(page.getByRole('heading', { name: /Cuentas \(\d+\)/ })).toBeVisible()
  await expect(page.getByRole('cell', { name: 'Ahorros' }).first()).toBeVisible()

  await page.getByLabel('Titular').selectOption({ label: `${customerName} User` })
  await page.getByLabel('Tipo').selectOption('CHECKING')
  const checkingResponse = page.waitForResponse(response =>
    response.url().includes('/api/v1/accounts') && response.request().method() === 'POST')
  await page.getByRole('button', { name: 'Crear cuenta' }).click()
  expect((await checkingResponse).status()).toBe(201)
  await expect(page.getByRole('cell', { name: 'Corriente' }).first()).toBeVisible()

  const customersResponse = await page.request.get('/api/v1/customers')
  const customers = await customersResponse.json() as Array<{ id: string; firstNames: string }>
  const customer = customers.find(row => row.firstNames === customerName)
  expect(customer).toBeTruthy()
  const accountRowsResponse = await page.request.get('/api/v1/accounts')
  const accountRows = await accountRowsResponse.json() as Array<{ id: string; customerId: string; number: string; type: 'SAVINGS' | 'CHECKING' }>
  const savings = accountRows.find(row => row.customerId === customer?.id && row.type === 'SAVINGS')
  const checking = accountRows.find(row => row.customerId === customer?.id && row.type === 'CHECKING')
  expect(savings).toBeTruthy()
  expect(checking).toBeTruthy()

  await page.getByRole('button', { name: 'Transacciones' }).click()
  const deposit = page.locator('section').filter({ hasText: 'Consignación' }).first()
  await deposit.getByLabel('Cuenta').selectOption({ label: savings?.number })
  await deposit.getByLabel('Monto').fill('1000000')
  const depositResponse = page.waitForResponse(response =>
    response.url().includes('/api/v1/transactions/deposits') && response.request().method() === 'POST')
  await deposit.getByRole('button', { name: 'Confirmar' }).click()
  expect((await depositResponse).status()).toBe(200)
  await expect(page.getByText('Operación confirmada.')).toBeVisible()

  const transfer = page.locator('section').filter({ hasText: 'Transferencia' }).first()
  await transfer.getByLabel('Origen').selectOption({ label: savings?.number })
  await transfer.getByLabel('Destino').selectOption({ label: checking?.number })
  await transfer.getByLabel('Monto').fill('300000')
  const transferResponse = page.waitForResponse(response =>
    response.url().includes('/api/v1/transactions/transfers') && response.request().method() === 'POST')
  await transfer.getByRole('button', { name: 'Confirmar' }).click()
  expect((await transferResponse).status()).toBe(200)
  await expect(page.getByText('Operación confirmada.')).toBeVisible()

  const withdrawal = page.locator('section').filter({ hasText: 'Retiro' }).first()
  await withdrawal.getByLabel('Cuenta').selectOption({ label: checking?.number })
  await withdrawal.getByLabel('Monto').fill('100000')
  const withdrawalResponse = page.waitForResponse(response =>
    response.url().includes('/api/v1/transactions/withdrawals') && response.request().method() === 'POST')
  await withdrawal.getByRole('button', { name: 'Confirmar' }).click()
  expect((await withdrawalResponse).status()).toBe(200)
  await expect(page.getByText('Operación confirmada.')).toBeVisible()

  const accountsResponse = await page.request.get('/api/v1/accounts')
  expect(accountsResponse.ok()).toBeTruthy()
  const accounts = await accountsResponse.json() as Array<{ number: string; balance: string }>
  const finalSavings = accounts.find(account => account.number === savings?.number)
  const finalChecking = accounts.find(account => account.number === checking?.number)
  expect(finalSavings?.balance).toBe('700000.00')
  expect(finalChecking?.balance).toBe('200000.00')
})
