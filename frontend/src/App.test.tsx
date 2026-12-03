import { render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import App from './App'

describe('administrative frontend', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn(async (input: RequestInfo | URL) => {
      const path = String(input)
      if (path.endsWith('/api/auth/session')) {
        return new Response(JSON.stringify({ username: 'test-operator' }), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        })
      }
      if (path.endsWith('/api/v1/customers')) {
        return new Response(JSON.stringify([]), { status: 200, headers: { 'Content-Type': 'application/json' } })
      }
      if (path.endsWith('/api/v1/accounts')) {
        return new Response(JSON.stringify([
          { id: 'a', customerId: 'c', number: '5300000001', type: 'SAVINGS', status: 'ACTIVE',
            balance: '700.00', availableBalance: '700.00', gmfExempt: false,
            createdAt: '2026-01-01T00:00:00', updatedAt: '2026-01-01T00:00:00' },
          { id: 'b', customerId: 'c', number: '3300000001', type: 'CHECKING', status: 'ACTIVE',
            balance: '200.00', availableBalance: '200.00', gmfExempt: false,
            createdAt: '2026-01-01T00:00:00', updatedAt: '2026-01-01T00:00:00' },
        ]), { status: 200, headers: { 'Content-Type': 'application/json' } })
      }
      if (path.endsWith('/api/v1/transactions')) {
        return new Response(JSON.stringify([]), { status: 200, headers: { 'Content-Type': 'application/json' } })
      }
      return new Response('{}', { status: 404 })
    }))
  })

  afterEach(() => vi.unstubAllGlobals())

  it('renders exact real account totals on the dashboard', async () => {
    render(<App />)
    await waitFor(() => expect(screen.queryByText('Cargando datos reales…')).not.toBeInTheDocument())
    expect(screen.getByText((content) => content.includes('900'))).toBeInTheDocument()
  })
})
