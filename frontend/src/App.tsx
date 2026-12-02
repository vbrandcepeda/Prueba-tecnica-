import { useEffect, useMemo, useState } from 'react'
import type { FormEvent } from 'react'
import { api } from './api'
import type { Account, Customer, Operation } from './api'
import './App.css'

type Section = 'dashboard' | 'customers' | 'accounts' | 'transactions'

const money = new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 0 })

function App() {
  const [section, setSection] = useState<Section>('dashboard')
  const [customers, setCustomers] = useState<Customer[]>([])
  const [accounts, setAccounts] = useState<Account[]>([])
  const [operations, setOperations] = useState<Operation[]>([])
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  async function refresh() {
    setLoading(true)
    setError('')
    try {
      const [customerRows, accountRows, operationRows] = await Promise.all([
        api.customers.list(),
        api.accounts.list(),
        api.transactions.list(),
      ])
      setCustomers(customerRows)
      setAccounts(accountRows)
      setOperations(operationRows)
    } catch (exception) {
      setError(exception instanceof Error ? exception.message : 'No fue posible cargar los datos')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void (async () => {
      try {
        const [customerRows, accountRows, operationRows] = await Promise.all([
          api.customers.list(),
          api.accounts.list(),
          api.transactions.list(),
        ])
        setCustomers(customerRows)
        setAccounts(accountRows)
        setOperations(operationRows)
      } catch (exception) {
        setError(exception instanceof Error ? exception.message : 'No fue posible cargar los datos')
      } finally {
        setLoading(false)
      }
    })()
  }, [])

  const totalBalance = useMemo(
    () => accounts.reduce((sum, account) => sum + Number(account.balance), 0),
    [accounts],
  )

  async function createCustomer(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    setError('')
    setMessage('')
    try {
      await api.customers.create({
        identificationType: String(form.get('identificationType')),
        identificationNumber: String(form.get('identificationNumber')),
        firstNames: String(form.get('firstNames')),
        lastName: String(form.get('lastName')),
        email: String(form.get('email') || ''),
        birthDate: String(form.get('birthDate')),
      } as Omit<Customer, 'id' | 'createdAt' | 'updatedAt'>)
      setMessage('Cliente registrado.')
      formElement.reset()
      await refresh()
    } catch (exception) {
      setError(exception instanceof Error ? exception.message : 'No fue posible registrar el cliente')
    }
  }

  async function deleteCustomer(id: string) {
    if (!window.confirm('¿Eliminar este cliente?')) return
    try {
      await api.customers.delete(id)
      setMessage('Cliente eliminado.')
      await refresh()
    } catch (exception) {
      setError(exception instanceof Error ? exception.message : 'No fue posible eliminar el cliente')
    }
  }

  async function createAccount(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    try {
      await api.accounts.create({
        customerId: String(form.get('customerId')),
        type: String(form.get('type')) as 'SAVINGS' | 'CHECKING',
        gmfExempt: form.get('gmfExempt') === 'on',
      })
      setMessage('Cuenta creada.')
      formElement.reset()
      await refresh()
    } catch (exception) {
      setError(exception instanceof Error ? exception.message : 'No fue posible crear la cuenta')
    }
  }

  async function runTransaction(event: FormEvent<HTMLFormElement>, kind: 'deposit' | 'withdraw' | 'transfer') {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    const amount = Number(form.get('amount'))
    const key = `${kind}-${crypto.randomUUID()}`
    try {
      if (kind === 'deposit') {
        await api.transactions.deposit({ accountId: String(form.get('accountId')), amount, idempotencyKey: key })
      } else if (kind === 'withdraw') {
        await api.transactions.withdraw({ accountId: String(form.get('accountId')), amount, idempotencyKey: key })
      } else {
        await api.transactions.transfer({
          sourceAccountId: String(form.get('sourceAccountId')),
          destinationAccountId: String(form.get('destinationAccountId')),
          amount,
          idempotencyKey: key,
        })
      }
      setMessage('Operación confirmada.')
      formElement.reset()
      await refresh()
    } catch (exception) {
      setError(exception instanceof Error ? exception.message : 'La operación fue rechazada')
    }
  }

  return (
    <div className="shell">
      <aside>
        <div className="brand"><strong>TBC</strong><span>BANKING CORE</span></div>
        <nav aria-label="Navegación principal">
          {([
            ['dashboard', 'Inicio'],
            ['customers', 'Clientes'],
            ['accounts', 'Cuentas'],
            ['transactions', 'Transacciones'],
          ] as [Section, string][]).map(([key, label]) =>
            <button key={key} className={section === key ? 'active' : ''} onClick={() => setSection(key)}>{label}</button>,
          )}
        </nav>
        <small>Entorno de demostración</small>
      </aside>

      <main>
        <header>
          <div>
            <p className="eyebrow">Trinity Banking Core</p>
            <h1>{section === 'dashboard' ? 'Panel administrativo' : section === 'customers' ? 'Gestión de clientes' : section === 'accounts' ? 'Productos financieros' : 'Operaciones financieras'}</h1>
          </div>
          <button className="primary" onClick={() => setSection('transactions')}>Nueva transacción</button>
        </header>

        {(message || error) && (
          <div className={error ? 'notice error' : 'notice success'} role="alert">
            {error || message}
            <button aria-label="Cerrar" onClick={() => { setMessage(''); setError('') }}>×</button>
          </div>
        )}

        {loading ? <p className="loading">Cargando datos reales…</p> : section === 'dashboard' ? (
          <Dashboard customers={customers} accounts={accounts} operations={operations} totalBalance={totalBalance} />
        ) : section === 'customers' ? (
          <Customers customers={customers} createCustomer={createCustomer} deleteCustomer={deleteCustomer} />
        ) : section === 'accounts' ? (
          <Accounts accounts={accounts} customers={customers} createAccount={createAccount} />
        ) : (
          <Transactions accounts={accounts} operations={operations} runTransaction={runTransaction} />
        )}
      </main>
    </div>
  )
}

function Dashboard({ customers, accounts, operations, totalBalance }: {
  customers: Customer[]; accounts: Account[]; operations: Operation[]; totalBalance: number
}) {
  return (
    <>
      <section className="cards">
        <article><span>Clientes registrados</span><strong>{customers.length}</strong></article>
        <article><span>Cuentas activas</span><strong>{accounts.filter(account => account.status === 'ACTIVE').length}</strong></article>
        <article><span>Saldo total</span><strong>{money.format(totalBalance)}</strong></article>
        <article><span>Operaciones</span><strong>{operations.length}</strong></article>
      </section>
      <section className="panel">
        <h2>Últimos movimientos</h2>
        {operations.length === 0 ? <p className="empty">Aún no existen operaciones.</p> :
          <OperationsTable operations={operations.slice(0, 12)} />}
      </section>
    </>
  )
}

function Customers({ customers, createCustomer, deleteCustomer }: {
  customers: Customer[]; createCustomer: (event: FormEvent<HTMLFormElement>) => Promise<void>; deleteCustomer: (id: string) => Promise<void>
}) {
  return (
    <div className="grid">
      <section className="panel">
        <h2>Registrar cliente</h2>
        <form onSubmit={createCustomer} className="form">
          <label>Tipo<select name="identificationType" required><option value="CC">CC</option><option value="CE">CE</option><option value="PP">Pasaporte</option></select></label>
          <label>Número<input name="identificationNumber" required minLength={1} /></label>
          <label>Nombres<input name="firstNames" required minLength={2} /></label>
          <label>Apellido<input name="lastName" required minLength={2} /></label>
          <label>Correo<input name="email" type="email" /></label>
          <label>Fecha de nacimiento<input name="birthDate" type="date" required /></label>
          <button className="primary" type="submit">Registrar</button>
        </form>
      </section>
      <section className="panel wide">
        <h2>Clientes ({customers.length})</h2>
        {customers.length === 0 ? <p className="empty">No hay clientes registrados.</p> :
          <div className="table-wrap"><table><thead><tr><th>Identificación</th><th>Nombre</th><th>Correo</th><th></th></tr></thead>
            <tbody>{customers.map(customer => <tr key={customer.id}>
              <td>{customer.identificationType} {customer.identificationNumber}</td>
              <td>{customer.firstNames} {customer.lastName}</td>
              <td>{customer.email || '—'}</td>
              <td><button className="danger" onClick={() => void deleteCustomer(customer.id)}>Eliminar</button></td>
            </tr>)}</tbody></table></div>}
      </section>
    </div>
  )
}

function Accounts({ accounts, customers, createAccount }: {
  accounts: Account[]; customers: Customer[]; createAccount: (event: FormEvent<HTMLFormElement>) => Promise<void>
}) {
  return (
    <div className="grid">
      <section className="panel">
        <h2>Nueva cuenta</h2>
        <form onSubmit={createAccount} className="form">
          <label>Titular<select name="customerId" required><option value="">Seleccione</option>{customers.map(customer =>
            <option value={customer.id} key={customer.id}>{customer.firstNames} {customer.lastName}</option>)}</select></label>
          <label>Tipo<select name="type"><option value="SAVINGS">Ahorros</option><option value="CHECKING">Corriente</option></select></label>
          <label className="check"><input type="checkbox" name="gmfExempt" /> Exenta GMF</label>
          <button className="primary" type="submit">Crear cuenta</button>
        </form>
      </section>
      <section className="panel wide">
        <h2>Cuentas ({accounts.length})</h2>
        {accounts.length === 0 ? <p className="empty">No hay cuentas registradas.</p> :
          <div className="table-wrap"><table><thead><tr><th>Número</th><th>Tipo</th><th>Estado</th><th>Saldo</th><th>Disponible</th></tr></thead>
            <tbody>{accounts.map(account => <tr key={account.id}>
              <td>{account.number}</td><td>{account.type === 'SAVINGS' ? 'Ahorros' : 'Corriente'}</td>
              <td><span className={`status ${account.status.toLowerCase()}`}>{account.status}</span></td>
              <td>{money.format(Number(account.balance))}</td><td>{money.format(Number(account.availableBalance))}</td>
            </tr>)}</tbody></table></div>}
      </section>
    </div>
  )
}

function Transactions({ accounts, operations, runTransaction }: {
  accounts: Account[]; operations: Operation[];
  runTransaction: (event: FormEvent<HTMLFormElement>, kind: 'deposit' | 'withdraw' | 'transfer') => Promise<void>
}) {
  return (
    <div className="grid">
      {(['deposit', 'withdraw', 'transfer'] as const).map(kind => (
        <section className="panel" key={kind}>
          <h2>{kind === 'deposit' ? 'Consignación' : kind === 'withdraw' ? 'Retiro' : 'Transferencia'}</h2>
          <form onSubmit={event => void runTransaction(event, kind)} className="form">
            {kind === 'transfer' ? <>
              <label>Origen<select name="sourceAccountId" required><option value="">Seleccione</option>{accounts.map(a => <option key={a.id} value={a.id}>{a.number}</option>)}</select></label>
              <label>Destino<select name="destinationAccountId" required><option value="">Seleccione</option>{accounts.map(a => <option key={a.id} value={a.id}>{a.number}</option>)}</select></label>
            </> : <label>Cuenta<select name="accountId" required><option value="">Seleccione</option>{accounts.map(a => <option key={a.id} value={a.id}>{a.number}</option>)}</select></label>}
            <label>Monto<input name="amount" type="number" min="0.01" step="0.01" required /></label>
            <button className="primary" type="submit" disabled={accounts.length === 0}>Confirmar</button>
          </form>
        </section>
      ))}
      <section className="panel wide"><h2>Historial</h2>
        {operations.length === 0 ? <p className="empty">Aún no existen operaciones.</p> : <OperationsTable operations={operations} />}
      </section>
    </div>
  )
}

function OperationsTable({ operations }: { operations: Operation[] }) {
  const labels: Record<Operation['type'], string> = { DEPOSIT: 'Consignación', WITHDRAWAL: 'Retiro', TRANSFER: 'Transferencia' }
  return <div className="table-wrap"><table><thead><tr><th>Operación</th><th>Cuenta origen</th><th>Cuenta destino</th><th>Monto</th><th>Estado</th></tr></thead>
    <tbody>{operations.map(operation => <tr key={operation.id}>
      <td>{labels[operation.type]}</td>
      <td>{operation.sourceAccountId?.slice(0, 8) || '—'}</td>
      <td>{operation.destinationAccountId?.slice(0, 8) || '—'}</td>
      <td>{money.format(Number(operation.amount))}</td>
      <td><span className="status active">{operation.status}</span></td>
    </tr>)}</tbody></table></div>
}

export default App
