export function parseMoney(value: string): bigint {
  const trimmed = value.trim()
  if (!/^[+-]?(?:\d+|\d+\.\d{1,2})$/.test(trimmed)) {
    throw new Error('Formato monetario inválido')
  }
  const sign = trimmed.startsWith('-') ? -1n : 1n
  const unsigned = trimmed.replace(/^[+-]/, '')
  const [integer = '0', fraction = ''] = unsigned.split('.')
  const cents = (BigInt(integer) * 100n) + BigInt((fraction + '00').slice(0, 2))
  return sign * cents
}

export function formatMoney(cents: bigint): string {
  const negative = cents < 0n
  const absolute = negative ? -cents : cents
  const pesos = absolute / 100n
  const fraction = (absolute % 100n).toString().padStart(2, '0')
  const formattedPesos = pesos.toString().replace(/\B(?=(\d{3})+(?!\d))/g, '.')
  return `${negative ? '-' : ''}$${formattedPesos},${fraction}`
}

export function sumMoney(values: Array<bigint>): bigint {
  return values.reduce((sum, value) => sum + value, 0n)
}
