import type { ReactNode } from 'react'

import {
  describe,
  it,
  expect,
  vi,
} from 'vitest'

import {
  renderHook,
  waitFor,
  act,
} from '@testing-library/react'

import {
  QueryClient,
  QueryClientProvider,
} from '@tanstack/react-query'

import { marketApi } from '../../api/marketApi'

import {
  useSymbols,
  useAnalytics,
  useTrades,
  useMetrics,
  useFeedHealth,
  useAnomalies,
  useIncidents,
  useIncident,
  useReplay,
} from '../useMarketData'

import type {
  IncidentDetailResponse,
  ReplayResponse,
} from '../../types/market'

vi.mock('../../api/marketApi', () => ({
  marketApi: {
    getSymbols: vi.fn(),
    getAllAnalytics: vi.fn(),
    getTrades: vi.fn(),
    getMetrics: vi.fn(),
    getHealth: vi.fn(),
    getAnomalySummary: vi.fn(),
    getIncidents: vi.fn(),
    getIncident: vi.fn(),
    replayIncident: vi.fn(),
  },
}))

function createWrapper() {

  const queryClient = new QueryClient({
    defaultOptions: {
      queries: {
        retry: false,
        gcTime: 0,
        refetchInterval: false,
      },
      mutations: {
        retry: false,
      },
    },
  })

  return function Wrapper({
    children,
  }: {
    children: ReactNode
  }) {
    return (
      <QueryClientProvider client={queryClient}>
        {children}
      </QueryClientProvider>
    )
  }
}

describe('Market Data Hooks', () => {

  it('fetches symbols', async () => {

    vi.mocked(marketApi.getSymbols)
      .mockResolvedValue([{ symbol: 'AAPL' }])

    const { result } = renderHook(
      () => useSymbols(),
      { wrapper: createWrapper() }
    )

    await waitFor(() =>
      expect(result.current.isSuccess).toBe(true)
    )

    expect(result.current.data).toEqual([
      { symbol: 'AAPL' },
    ])
  })

  it('fetches market analytics', async () => {

    vi.mocked(marketApi.getAllAnalytics)
      .mockResolvedValue([])

    const { result } = renderHook(
      () => useAnalytics(),
      { wrapper: createWrapper() }
    )

    await waitFor(() =>
      expect(result.current.isSuccess).toBe(true)
    )

    expect(marketApi.getAllAnalytics)
      .toHaveBeenCalled()
  })

  it('fetches trades for a selected symbol', async () => {

    vi.mocked(marketApi.getTrades)
      .mockResolvedValue({
        items: [],
        count: 0,
        limit: 100,
      })

    const { result } = renderHook(
      () => useTrades('AAPL'),
      { wrapper: createWrapper() }
    )

    await waitFor(() =>
      expect(result.current.isSuccess).toBe(true)
    )

    expect(marketApi.getTrades)
      .toHaveBeenCalledWith('AAPL')
  })

  it('does not fetch trades without a symbol', () => {

    const { result } = renderHook(
      () => useTrades(''),
      { wrapper: createWrapper() }
    )

    expect(result.current.fetchStatus).toBe('idle')

    expect(marketApi.getTrades)
      .not.toHaveBeenCalled()
  })

  it('fetches system metrics', async () => {

    vi.mocked(marketApi.getMetrics)
      .mockResolvedValue({
        market: {
          received: 100,
          published: 100,
          processed: 100,
          rejected: 0,
          failed: 0,
          rejectionRate: 0,
        },
        persistence: {
          inserted: 100,
          duplicates: 0,
          unknown: 0,
          rejected: 0,
          failed: 0,
          batches: 1,
        },
      })

    const { result } = renderHook(
      () => useMetrics(),
      { wrapper: createWrapper() }
    )

    await waitFor(() =>
      expect(result.current.isSuccess).toBe(true)
    )

    expect(
      result.current.data?.market.processed
    ).toBe(100)
  })

  it('fetches feed health', async () => {

    vi.mocked(marketApi.getHealth)
      .mockResolvedValue([
        {
          symbol: 'AAPL',
          health: 'HEALTHY',
        },
      ])

    const { result } = renderHook(
      () => useFeedHealth(),
      { wrapper: createWrapper() }
    )

    await waitFor(() =>
      expect(result.current.isSuccess).toBe(true)
    )

    expect(result.current.data?.[0].health)
      .toBe('HEALTHY')
  })

  it('fetches anomalies', async () => {

    vi.mocked(marketApi.getAnomalySummary)
      .mockResolvedValue({
        totalAnomalies: 2,
        criticalAnomalies: 1,
        countsByType: {
          PRICE_SPIKE: 2,
        },
      })

    const { result } = renderHook(
      () => useAnomalies(),
      { wrapper: createWrapper() }
    )

    await waitFor(() =>
      expect(result.current.isSuccess).toBe(true)
    )

    expect(result.current.data?.totalAnomalies)
      .toBe(2)
  })

  it('fetches filtered incidents', async () => {

    vi.mocked(marketApi.getIncidents)
      .mockResolvedValue({
        items: [],
        count: 0,
        limit: 20,
      })

    const { result } = renderHook(
      () => useIncidents('NVDA'),
      { wrapper: createWrapper() }
    )

    await waitFor(() =>
      expect(result.current.isSuccess).toBe(true)
    )

    expect(marketApi.getIncidents)
      .toHaveBeenCalledWith(20, 'NVDA')
  })

  it('fetches incident details', async () => {

    const incident: IncidentDetailResponse = {
      incidentId: 'incident-1',
      symbol: 'AAPL',
      status: 'COMPLETED',
      trigger: {
        anomalyId: 'anomaly-1',
        type: 'PRICE_SPIKE',
        severity: 'CRITICAL',
        symbol: 'AAPL',
        detectedAt: '2026-12-16T15:30:00Z',
        description: 'Price spike',
        metadata: {},
      },
      captureStart: '2026-12-16T15:29:00Z',
      captureEnd: '2026-12-16T15:31:00Z',
      eventCount: 0,
      events: [],
    }

    vi.mocked(marketApi.getIncident)
      .mockResolvedValue(incident)

    const { result } = renderHook(
      () => useIncident('incident-1'),
      { wrapper: createWrapper() }
    )

    await waitFor(() =>
      expect(result.current.isSuccess).toBe(true)
    )

    expect(result.current.data).toEqual(incident)
  })

  it('does not fetch an empty incident ID', () => {

    const { result } = renderHook(
      () => useIncident(''),
      { wrapper: createWrapper() }
    )

    expect(result.current.fetchStatus).toBe('idle')

    expect(marketApi.getIncident)
      .not.toHaveBeenCalled()
  })

  it('handles query failures', async () => {

    vi.mocked(marketApi.getSymbols)
      .mockRejectedValue(new Error('Network failure'))

    const { result } = renderHook(
      () => useSymbols(),
      { wrapper: createWrapper() }
    )

    await waitFor(() =>
      expect(result.current.isError).toBe(true)
    )

    expect(result.current.error?.message)
      .toBe('Network failure')
  })

  it('executes replay mutations', async () => {

    const response: ReplayResponse = {
      replayId: 'replay-1',
      incidentId: 'incident-1',
      symbol: 'AAPL',
      mode: 'INSTANT',
      status: 'COMPLETED',
      startedAt: '2026-12-16T15:30:00Z',
      completedAt: '2026-12-16T15:30:01Z',
      executionDurationMillis: 1000,
      totalEvents: 100,
      processedEvents: 100,
      failedEvents: 0,
      successRate: 100,
      eventsPerSecond: 100,
      originalAnomalyReproduced: true,
      exactMatch: true,
      matchLevel: 'EXACT',
      differences: [],
      originalTrigger: {
        anomalyId: 'anomaly-1',
        type: 'PRICE_SPIKE',
        severity: 'CRITICAL',
        symbol: 'AAPL',
        detectedAt: '2026-12-16T15:30:00Z',
        description: 'Price spike',
        metadata: {},
      },
      detectedAnomalies: [],
    }

    vi.mocked(marketApi.replayIncident)
      .mockResolvedValue(response)

    const { result } = renderHook(
      () => useReplay(),
      { wrapper: createWrapper() }
    )

    const request = {
      mode: 'INSTANT',
      speedMultiplier: 1,
    }

    await act(async () => {
      await result.current.mutateAsync({
        incidentId: 'incident-1',
        request,
      })
    })

    await waitFor(() =>
      expect(result.current.isSuccess).toBe(true)
    )

    expect(marketApi.replayIncident)
      .toHaveBeenCalledWith('incident-1', request)

    expect(result.current.data).toEqual(response)
  })
})