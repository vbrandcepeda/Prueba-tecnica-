import { test, expect } from '@playwright/test'

async function signIn(page: import('@playwright/test').Page) {
  const username = process.env.TRINITY_OPERATOR_USERNAME || 'trinity.operator'
  const password = process.env.TRINITY_OPERATOR_PASSWORD
  if (!password) throw new Error('TRINITY_OPERATOR_PASSWORD must be provided for Playwright.')
  await page.getByLabel('Usuario').fill(username)
  await page.getByLabel('Contraseña').fill(password)
  await page.getByRole('button', { name: 'Iniciar sesión' }).click()
}

test('loads the integrated administrative frontend', async ({ page }) => {
  await page.goto('/')
  expect((await page.request.get('/api/v1/customers')).status()).toBe(401)
  const csrfResponse = await page.request.get('/api/auth/csrf')
  expect(csrfResponse.ok()).toBeTruthy()
  const csrf = await csrfResponse.json() as { token: string }
  expect((await page.request.post('/api/auth/login', {
    data: { username: 'trinity.operator', password: 'invalid-test-password' },
    headers: { 'X-XSRF-TOKEN': csrf.token },
  })).status()).toBe(401)
  await signIn(page)
  await expect(page.getByRole('heading', { name: 'Panel administrativo' })).toBeVisible()
  await expect(page.getByText('Cuentas activas')).toBeVisible()
  const sessionCookie = (await page.context().cookies()).find(cookie => cookie.name === 'JSESSIONID')
  expect(sessionCookie?.httpOnly).toBe(true)
  expect(sessionCookie?.sameSite).toBe('Lax')
  await page.getByRole('button', { name: 'Clientes' }).click()
  await expect(page.getByRole('heading', { name: 'Gestión de clientes' })).toBeVisible()
  await page.getByRole('button', { name: 'Cerrar sesión' }).click()
  await expect(page.getByRole('heading', { name: 'Acceso de operador' })).toBeVisible()
  expect((await page.request.get('/api/v1/customers')).status()).toBe(401)
})

test('executes the complete financial acceptance circuit', async ({ page }) => {
  const suffix = Date.now().toString().slice(-8)
  const customerName = `Residual${suffix}`
  const customerEmail = `residual-${suffix}@example.test`
  await page.goto('/')
  await signIn(page)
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
  const depositResult = await depositResponse
  expect(depositResult.status()).toBe(200)
  const depositOperation = await depositResult.json() as { id: string; initiatedBy: string }
  expect(depositOperation.initiatedBy).toBe(process.env.TRINITY_OPERATOR_USERNAME || 'trinity.operator')
  await expect(page.getByText('Operación confirmada.')).toBeVisible()

  await page.getByRole('button', { name: `Consultar ${depositOperation.id}` }).click()
  await expect(page.getByRole('heading', { name: 'Detalle de operación' })).toBeVisible()
  await expect(page.getByText(depositOperation.id)).toBeVisible()
  await page.getByRole('button', { name: 'Cerrar detalle' }).click()
  await page.getByRole('button', { name: `Corregir ${depositOperation.id}` }).click()
  const correctionForm = page.getByRole('form', { name: 'Corrección financiera' })
  await correctionForm.getByLabel('Monto corregido').fill('1100000')
  await correctionForm.getByLabel('Motivo').fill('Corrección del monto de la consignación')
  const correctionResponse = page.waitForResponse(response =>
    response.url().endsWith(`/api/v1/transactions/${depositOperation.id}/corrections`)
    && response.request().method() === 'POST')
  await correctionForm.getByRole('button', { name: 'Confirmar corrección' }).click()
  const correctionResult = await correctionResponse
  expect(correctionResult.status()).toBe(200)
  const correction = await correctionResult.json() as {
    originalOperationId: string
    compensation: { id: string; correctionOfOperationId: string }
    replacement: { id: string; amount: string; replacementForOperationId: string }
  }
  expect(correction.originalOperationId).toBe(depositOperation.id)
  expect(correction.compensation.correctionOfOperationId).toBe(depositOperation.id)
  expect(correction.replacement.replacementForOperationId).toBe(depositOperation.id)
  expect(correction.replacement.amount).toBe('1100000.00')
  await expect(page.getByText('Corrección registrada mediante compensación y sustitución.')).toBeVisible()
  await page.getByRole('button', { name: `Consultar ${correction.replacement.id}` }).click()
  await expect(page.getByText(`Sustituye a: ${depositOperation.id}`)).toBeVisible()
  await expect(page.getByText('Corrección del monto de la consignación')).toBeVisible()
  await page.getByRole('button', { name: 'Cerrar detalle' }).click()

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
  expect(finalSavings?.balance).toBe('800000.00')

  const additionalDeposit = page.locator('section').filter({ hasText: 'Consignación' }).first()
  await additionalDeposit.getByLabel('Cuenta').selectOption({ label: savings?.number })
  await additionalDeposit.getByLabel('Monto').fill('50000')
  const additionalDepositResponse = page.waitForResponse(response =>
    response.url().includes('/api/v1/transactions/deposits') && response.request().method() === 'POST')
  await additionalDeposit.getByRole('button', { name: 'Confirmar' }).click()
  const additionalDepositResult = await additionalDepositResponse
  expect(additionalDepositResult.status()).toBe(200)
  const additionalOperation = await additionalDepositResult.json() as { id: string }
  await expect(page.getByText('Operación confirmada.')).toBeVisible()

  await page.getByRole('button', { name: `Reversar ${additionalOperation.id}` }).click()
  const reversalForm = page.getByRole('form', { name: 'Reversión auditable' })
  await reversalForm.getByLabel('Motivo').fill('Reversión de prueba E2E')
  const reversalResponse = page.waitForResponse(response =>
    response.url().endsWith(`/api/v1/transactions/${additionalOperation.id}/reverse`)
    && response.request().method() === 'POST')
  await reversalForm.getByRole('button', { name: 'Registrar reversión' }).click()
  const reversalResult = await reversalResponse
  expect(reversalResult.status()).toBe(200)
  const reversal = await reversalResult.json() as { correctionOfOperationId: string; correctionReason: string }
  expect(reversal.correctionOfOperationId).toBe(additionalOperation.id)
  expect(reversal.correctionReason).toBe('Reversión de prueba E2E')
  await expect(page.getByText('Compensación registrada; la operación original se conservó.')).toBeVisible()

  const finalAccountsResponse = await page.request.get('/api/v1/accounts')
  const finalAccounts = await finalAccountsResponse.json() as Array<{ number: string; balance: string }>
  expect(finalAccounts.find(account => account.number === savings?.number)?.balance).toBe('800000.00')
  expect(finalAccounts.find(account => account.number === checking?.number)?.balance).toBe('200000.00')
})
