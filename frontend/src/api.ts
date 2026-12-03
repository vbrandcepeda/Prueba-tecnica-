export type Customer = {
  id: string
  identificationType: string
  identificationNumber: string
  firstNames: string
  lastName: string
  email?: string
  birthDate: string
  createdAt: string
  updatedAt: string
}

export type Account = {
  id: string
  customerId: string
  number: string
  type: 'SAVINGS' | 'CHECKING'
  status: 'ACTIVE' | 'INACTIVE' | 'CANCELLED'
  balance: string
  availableBalance: string
  gmfExempt: boolean
  createdAt: string
  updatedAt: string
}

export type Operation = {
  id: string
  type: 'DEPOSIT' | 'WITHDRAWAL' | 'TRANSFER'
  sourceAccountId?: string
  destinationAccountId?: string
  amount: string
  status: string
  occurredAt: string
  correctionOfOperationId?: string
  replacementForOperationId?: string
  correctionReason?: string
  movements: Movement[]
}

export type Movement = {
  id: string
  accountId: string
  type: 'DEBIT' | 'CREDIT'
  amount: string
  balanceAfter: string
  occurredAt: string
}

export type AccountStatement = {
  accountId: string
  openingBalance: string
  closingBalance: string
  generatedAt: string
  movements: Movement[]
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(`/api${path}`, {
    ...init,
    headers: { 'Content-Type': 'application/json', ...init?.headers },
  })
  if (!response.ok) {
    const problem = await response.json().catch(() => null)
    throw new Error(problem?.detail || `HTTP ${response.status}`)
  }
  if (response.status === 204) return undefined as T
  return response.json() as Promise<T>
}

export const api = {
  customers: {
    list: () => request<Customer[]>('/v1/customers'),
    get: (id: string) => request<Customer>(`/v1/customers/${id}`),
    create: (body: Omit<Customer, 'id' | 'createdAt' | 'updatedAt'>) =>
      request<Customer>('/v1/customers', { method: 'POST', body: JSON.stringify(body) }),
    update: (id: string, body: Omit<Customer, 'id' | 'createdAt' | 'updatedAt'>) =>
      request<Customer>(`/v1/customers/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
    delete: (id: string) => request<void>(`/v1/customers/${id}`, { method: 'DELETE' }),
  },
  accounts: {
    list: () => request<Account[]>('/v1/accounts'),
    create: (body: { customerId: string; type: 'SAVINGS' | 'CHECKING'; gmfExempt: boolean }) =>
      request<Account>('/v1/accounts', { method: 'POST', body: JSON.stringify(body) }),
    get: (id: string) => request<Account>(`/v1/accounts/${id}`),
    updateGmf: (id: string, gmfExempt: boolean) =>
      request<Account>(`/v1/accounts/${id}`, { method: 'PUT', body: JSON.stringify({ gmfExempt }) }),
    activate: (id: string) =>
      request<Account>(`/v1/accounts/${id}/activate`, { method: 'POST' }),
    inactivate: (id: string) =>
      request<Account>(`/v1/accounts/${id}/inactivate`, { method: 'POST' }),
    cancel: (id: string) =>
      request<Account>(`/v1/accounts/${id}/cancel`, { method: 'POST' }),
  },
  transactions: {
    deposit: (body: { accountId: string; amount: string; idempotencyKey: string }) =>
      request<Operation>('/v1/transactions/deposits', { method: 'POST', body: JSON.stringify(body) }),
    withdraw: (body: { accountId: string; amount: string; idempotencyKey: string }) =>
      request<Operation>('/v1/transactions/withdrawals', { method: 'POST', body: JSON.stringify(body) }),
    transfer: (body: { sourceAccountId: string; destinationAccountId: string; amount: string; idempotencyKey: string }) =>
      request<Operation>('/v1/transactions/transfers', { method: 'POST', body: JSON.stringify(body) }),
    get: (id: string) => request<Operation>(`/v1/transactions/${id}`),
    list: () => request<Operation[]>('/v1/transactions'),
    movements: (accountId: string) =>
      request<Movement[]>(`/v1/transactions/accounts/${accountId}/movements`),
    statement: (accountId: string) =>
      request<AccountStatement>(`/v1/transactions/accounts/${accountId}/statement`),
    reverse: (operationId: string, body: { idempotencyKey: string; reason: string }) =>
      request<Operation>(`/v1/transactions/${operationId}/reverse`, {
        method: 'POST',
        body: JSON.stringify(body),
      }),
    correct: (operationId: string, body: {
      sourceAccountId: string
      destinationAccountId?: string
      amount: string
      idempotencyKey: string
      reason: string
    }) =>
      request<{ originalOperationId: string; reason: string; compensation: Operation; replacement: Operation }>(
        `/v1/transactions/${operationId}/corrections`,
        { method: 'POST', body: JSON.stringify(body) },
      ),
  },
}
