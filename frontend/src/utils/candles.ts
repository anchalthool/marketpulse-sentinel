import type { TradeResponse } from '../types/market'

import type {
  CandlestickData,
  UTCTimestamp,
} from 'lightweight-charts'

export function aggregateCandles(
  trades: TradeResponse[],
  intervalSeconds = 60,
): CandlestickData<UTCTimestamp>[] {

  if (!Number.isInteger(intervalSeconds) ||
      intervalSeconds <= 0) {
    throw new Error('Invalid candle interval')
  }

  const buckets = new Map<
    number,
    CandlestickData<UTCTimestamp>
  >()

  const sorted = [...trades].sort(
    (a, b) =>
      new Date(a.eventTime).getTime() -
      new Date(b.eventTime).getTime()
  )

  for (const trade of sorted) {

    const timestamp = Math.floor(
      new Date(trade.eventTime).getTime() / 1000
    )

    const time =
      Math.floor(timestamp / intervalSeconds)
      * intervalSeconds

    const price = Number(trade.price)

    if (!Number.isFinite(price) ||
        !Number.isFinite(time) ||
        price <= 0) {
      continue
    }

    const existing = buckets.get(time)

    if (!existing) {
      buckets.set(time, {
        time: time as UTCTimestamp,
        open: price,
        high: price,
        low: price,
        close: price,
      })
    } else {
      existing.high = Math.max(existing.high, price)
      existing.low = Math.min(existing.low, price)
      existing.close = price
    }
  }

  return [...buckets.values()].sort(
    (a, b) => a.time - b.time
  )
}