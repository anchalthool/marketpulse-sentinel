import {
  describe,
  it,
  expect,
  vi,
  beforeEach,
} from 'vitest'

import {
  render,
  screen,
} from '@testing-library/react'

import userEvent from '@testing-library/user-event'

import type {
  TradeResponse,
} from '../../types/market'

import MarketChart from '../MarketChart'

const mocks = vi.hoisted(() => ({
  setData: vi.fn(),
  remove: vi.fn(),
  fitContent: vi.fn(),
  useTrades: vi.fn(),
  createChart: vi.fn(),
  addSeries: vi.fn(),
}))

vi.mock('lightweight-charts', () => ({
  createChart: mocks.createChart,

  CandlestickSeries: {},

  ColorType: {
    Solid: 'solid',
  },
}))

vi.mock('../../hooks/useMarketData', () => ({
  useTrades: mocks.useTrades,
}))

function trade(
  price: number,
  time: string,
): TradeResponse {

  return {
    exchange: 'TEST',
    symbol: 'AAPL',
    tradeId: time,
    price,
    quantity: 10,
    notionalValue: price * 10,
    eventTime: time,
    receivedTime: time,
    observedDelayMillis: 0,
  }
}

const trades = [
  trade(150, '2026-12-16T15:30:00Z'),
  trade(155, '2026-12-16T15:31:00Z'),
  trade(153, '2026-12-16T15:32:00Z'),
]

beforeEach(() => {

  mocks.addSeries.mockReturnValue({
    setData: mocks.setData,
  })

  mocks.createChart.mockReturnValue({
    addSeries: mocks.addSeries,
    remove: mocks.remove,
    timeScale: () => ({
      fitContent: mocks.fitContent,
    }),
  })

  mocks.useTrades.mockReturnValue({
    data: {
      items: trades,
      count: trades.length,
      limit: 100,
    },
    isLoading: false,
    isError: false,
  })
})

describe('MarketChart', () => {

  it('initializes the financial chart', () => {

    render(<MarketChart symbol="AAPL" />)

    expect(mocks.createChart)
      .toHaveBeenCalledTimes(1)

    expect(mocks.addSeries)
      .toHaveBeenCalledTimes(1)
  })

  it('passes the selected symbol to the query', () => {

    render(<MarketChart symbol="NVDA" />)

    expect(mocks.useTrades)
      .toHaveBeenCalledWith('NVDA')
  })

  it('sets aggregated one-minute candles', () => {

    render(<MarketChart symbol="AAPL" />)

    expect(mocks.setData)
      .toHaveBeenCalledWith(
        expect.arrayContaining([
          expect.objectContaining({
            open: 150,
            high: 150,
            low: 150,
            close: 150,
          }),
        ])
      )

    const candles =
      mocks.setData.mock.calls.at(-1)?.[0]

    expect(candles).toHaveLength(3)

    expect(mocks.fitContent)
      .toHaveBeenCalled()
  })

  it('changes the candle aggregation interval', async () => {

    const user = userEvent.setup()

    render(<MarketChart symbol="AAPL" />)

    await user.click(
      screen.getByRole('button', { name: '5m' })
    )

    const candles =
      mocks.setData.mock.calls.at(-1)?.[0]

    expect(candles).toHaveLength(1)

    expect(candles[0]).toMatchObject({
      open: 150,
      high: 155,
      low: 150,
      close: 153,
    })
  })

  it('displays loading state', () => {

    mocks.useTrades.mockReturnValue({
      data: undefined,
      isLoading: true,
      isError: false,
    })

    render(<MarketChart symbol="AAPL" />)

    expect(
      screen.getByText('Loading trades...')
    ).toBeInTheDocument()
  })

  it('displays API failure state', () => {

    mocks.useTrades.mockReturnValue({
      data: undefined,
      isLoading: false,
      isError: true,
    })

    render(<MarketChart symbol="AAPL" />)

    expect(
      screen.getByText('Unable to retrieve trades')
    ).toBeInTheDocument()
  })

  it('displays empty market data state', () => {

    mocks.useTrades.mockReturnValue({
      data: {
        items: [],
        count: 0,
        limit: 100,
      },
      isLoading: false,
      isError: false,
    })

    render(<MarketChart symbol="AAPL" />)

    expect(
      screen.getByText('No recorded trades for AAPL')
    ).toBeInTheDocument()

    expect(mocks.setData)
      .toHaveBeenCalledWith([])

    expect(mocks.fitContent)
      .not.toHaveBeenCalled()
  })

  it('releases chart resources on unmount', () => {

    const { unmount } = render(
      <MarketChart symbol="AAPL" />
    )

    unmount()

    expect(mocks.remove)
      .toHaveBeenCalledTimes(1)
  })
})