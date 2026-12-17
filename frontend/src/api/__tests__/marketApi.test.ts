import { describe, it, expect, vi } from 'vitest'

import { getData, postData } from '../client'
import { marketApi } from '../marketApi'

vi.mock('../client', () => ({
  getData: vi.fn(),
  postData: vi.fn(),
}))

describe('Market API', () => {

  it('fetches configured symbols', () => {
    marketApi.getSymbols()

    expect(getData).toHaveBeenCalledWith(
      '/api/v1/symbols'
    )
  })

  it('fetches all analytics', () => {
    marketApi.getAllAnalytics()

    expect(getData).toHaveBeenCalledWith(
      '/api/v1/analytics'
    )
  })

  it('fetches analytics for one symbol', () => {
    marketApi.getAnalytics('AAPL')

    expect(getData).toHaveBeenCalledWith(
      '/api/v1/analytics/AAPL'
    )
  })

  it('encodes analytics symbols', () => {
    marketApi.getAnalytics('BRK/B')

    expect(getData).toHaveBeenCalledWith(
      '/api/v1/analytics/BRK%2FB'
    )
  })

  it('fetches trades with default limit', () => {
    marketApi.getTrades('AAPL')

    expect(getData).toHaveBeenCalledWith(
      '/api/v1/trades/AAPL',
      { limit: 100 }
    )
  })

  it('supports a custom trade limit', () => {
    marketApi.getTrades('MSFT', 50)

    expect(getData).toHaveBeenCalledWith(
      '/api/v1/trades/MSFT',
      { limit: 50 }
    )
  })

  it('encodes trade symbols', () => {
    marketApi.getTrades('BRK/B')

    expect(getData).toHaveBeenCalledWith(
      '/api/v1/trades/BRK%2FB',
      { limit: 100 }
    )
  })

  it('fetches feed health', () => {
    marketApi.getHealth()

    expect(getData).toHaveBeenCalledWith(
      '/api/v1/health'
    )
  })

  it('fetches system metrics', () => {
    marketApi.getMetrics()

    expect(getData).toHaveBeenCalledWith(
      '/api/v1/metrics'
    )
  })

  it('fetches anomaly summary', () => {
    marketApi.getAnomalySummary()

    expect(getData).toHaveBeenCalledWith(
      '/api/v1/anomalies/summary'
    )
  })

  it('fetches incidents with default limit', () => {
    marketApi.getIncidents()

    expect(getData).toHaveBeenCalledWith(
      '/api/v1/incidents',
      { limit: 20, symbol: undefined }
    )
  })

  it('filters incidents by symbol', () => {
    marketApi.getIncidents(10, 'NVDA')

    expect(getData).toHaveBeenCalledWith(
      '/api/v1/incidents',
      { limit: 10, symbol: 'NVDA' }
    )
  })

  it('fetches incident details', () => {
    marketApi.getIncident('incident-1')

    expect(getData).toHaveBeenCalledWith(
      '/api/v1/incidents/incident-1'
    )
  })

  it('submits a historical replay request', () => {

    const request = {
      mode: 'ACCELERATED',
      speedMultiplier: 10,
    }

    marketApi.replayIncident('incident-1', request)

    expect(postData).toHaveBeenCalledWith(
      '/api/v1/incidents/incident-1/replay',
      request
    )
  })
})