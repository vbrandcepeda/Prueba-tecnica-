import { describe, expect, it } from 'vitest'
import { formatMoney, parseMoney, sumMoney } from './money'

describe('exact money utilities', () => {
  it('handles decimal cents without floating point', () => {
    expect(parseMoney('0.01')).toBe(1n)
    expect(parseMoney('0.10')).toBe(10n)
    expect(parseMoney('0.20')).toBe(20n)
    expect(sumMoney([parseMoney('0.10'), parseMoney('0.20')])).toBe(30n)
  })

  it('handles negative values correctly', () => {
    expect(parseMoney('-1.25')).toBe(-125n)
    expect(parseMoney('-0.01')).toBe(-1n)
    expect(formatMoney(-125n)).toBe('-$1,25')
  })

  it('preserves large exact values and rejects invalid precision', () => {
    expect(parseMoney('90071992547409.93')).toBe(9007199254740993n)
    expect(parseMoney('99999999999999999.99')).toBe(9999999999999999999n)
    expect(() => parseMoney('1.001')).toThrow('Formato monetario inválido')
  })
})
