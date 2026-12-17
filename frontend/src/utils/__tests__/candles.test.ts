import {
  describe,
  it,
  expect,
} from 'vitest'

import { aggregateCandles } from '../candles'

import type {
  TradeResponse,
} from '../../types/market'

function trade(
  price: number,
  eventTime: string,
  tradeId = '1',
): TradeResponse {

  return {
    exchange: 'TEST',
    symbol: 'AAPL',
    tradeId,
    price,
    quantity: 10,
    notionalValue: price * 10,
    eventTime,
    receivedTime: eventTime,
    observedDelayMillis: 0,
  }
}

describe('aggregateCandles', () => {

  it('returns an empty array for no trades', () => {
    expect(aggregateCandles([])).toEqual([])
  })

  it('creates a candle from one trade', () => {

    const candles = aggregateCandles([
      trade(150, '2026-12-16T15:30:01Z'),
    ])

    expect(candles).toHaveLength(1)

    expect(candles[0]).toMatchObject({
      open: 150,
      high: 150,
      low: 150,
      close: 150,
    })
  })

  it('calculates correct OHLC values', () => {

    const candles = aggregateCandles([
      trade(150, '2026-12-16T15:30:01Z'),
      trade(155, '2026-12-16T15:30:10Z'),
      trade(145, '2026-12-16T15:30:20Z'),
      trade(153, '2026-12-16T15:30:50Z'),
    ])

    expect(candles).toHaveLength(1)

    expect(candles[0]).toMatchObject({
      open: 150,
      high: 155,
      low: 145,
      close: 153,
    })
  })

  it('sorts out-of-order trades chronologically', () => {

    const candles = aggregateCandles([
      trade(153, '2026-12-16T15:30:50Z'),
      trade(145, '2026-12-16T15:30:20Z'),
      trade(150, '2026-12-16T15:30:01Z'),
      trade(155, '2026-12-16T15:30:10Z'),
    ])

    expect(candles[0]).toMatchObject({
      open: 150,
      high: 155,
      low: 145,
      close: 153,
    })
  })

  it('creates separate one-minute buckets', () => {

    const candles = aggregateCandles([
      trade(150, '2026-12-16T15:30:01Z'),
      trade(151, '2026-12-16T15:31:01Z'),
      trade(152, '2026-12-16T15:32:01Z'),
    ], 60)

    expect(candles).toHaveLength(3)
  })

  it('aggregates five-minute candles', () => {

    const candles = aggregateCandles([
      trade(150, '2026-12-16T15:30:00Z'),
      trade(155, '2026-12-16T15:32:00Z'),
      trade(153, '2026-12-16T15:34:00Z'),
      trade(160, '2026-12-16T15:35:00Z'),
    ], 300)

    expect(candles).toHaveLength(2)

    expect(candles[0]).toMatchObject({
      open: 150,
      high: 155,
      low: 150,
      close: 153,
    })
  })

  it('rejects invalid intervals', () => {

    expect(() =>
      aggregateCandles([], 0)
    ).toThrow()

    expect(() =>
      aggregateCandles([], -60)
    ).toThrow()

    expect(() =>
      aggregateCandles([], 1.5)
    ).toThrow()
  })

  it('ignores invalid prices', () => {

    const candles = aggregateCandles([
      trade(-100, '2026-12-16T15:30:00Z'),
      trade(0, '2026-12-16T15:30:01Z'),
      trade(NaN, '2026-12-16T15:30:02Z'),
      trade(150, '2026-12-16T15:30:03Z'),
    ])

    expect(candles).toHaveLength(1)

    expect(candles[0].open).toBe(150)
  })

  it('ignores invalid timestamps', () => {

    expect(
      aggregateCandles([
        trade(150, 'invalid-date'),
      ])
    ).toEqual([])
  })

  it('does not mutate the original trades array', () => {

    const trades = [
      trade(155, '2026-12-16T15:32:00Z'),
      trade(150, '2026-12-16T15:30:00Z'),
    ]

    const original = structuredClone(trades)

    aggregateCandles(trades)

    expect(trades).toEqual(original)
  })
})