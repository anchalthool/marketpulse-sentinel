import type { ReactNode } from 'react'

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
  waitFor,
  within,
  fireEvent,
} from '@testing-library/react'

import userEvent from '@testing-library/user-event'

import {
  QueryClient,
  QueryClientProvider,
} from '@tanstack/react-query'

import {
  MemoryRouter,
  Routes,
  Route,
} from 'react-router-dom'

import { marketApi } from '../../api/marketApi'

import OverviewPage from '../OverviewPage'
import AnalyticsPage from '../AnalyticsPage'
import HealthPage from '../HealthPage'
import AnomaliesPage from '../AnomaliesPage'
import MetricsPage from '../MetricsPage'
import IncidentsPage from '../IncidentsPage'
import ReplayPage from '../ReplayPage'

import App from '../../App'

import {
  symbols,
  trade,
  analytics,
  health,
  metrics,
  anomalies,
  incidentSummary,
  incident,
  replay,
} from '../../test/fixtures'

vi.mock('../../api/marketApi', () => ({
  marketApi: {
    getSymbols: vi.fn(),
    getAllAnalytics: vi.fn(),
    getAnalytics: vi.fn(),
    getTrades: vi.fn(),
    getHealth: vi.fn(),
    getMetrics: vi.fn(),
    getAnomalySummary: vi.fn(),
    getIncidents: vi.fn(),
    getIncident: vi.fn(),
    replayIncident: vi.fn(),
  },
}))

vi.mock('../../components/MarketChart', () => ({
  default: ({ symbol }: { symbol: string }) => (
    <div data-testid="market-chart">
      Chart for {symbol}
    </div>
  ),
}))

vi.mock('recharts', () => ({
  ResponsiveContainer: ({
    children,
  }: {
    children: ReactNode
  }) => <div>{children}</div>,

  BarChart: ({
    children,
  }: {
    children: ReactNode
  }) => <div>{children}</div>,

  LineChart: ({
    children,
  }: {
    children: ReactNode
  }) => <div>{children}</div>,

  AreaChart: ({
    children,
  }: {
    children: ReactNode
  }) => <div>{children}</div>,

  Bar: () => null,
  Line: () => null,
  Area: () => null,
  XAxis: () => null,
  YAxis: () => null,
  CartesianGrid: () => null,
  Tooltip: () => null,
  Legend: () => null,
}))

function renderPage(
  page: ReactNode,
  path = '/',
) {
  const queryClient = new QueryClient({
    defaultOptions: {
      queries: {
        retry: false,
        gcTime: 0,
        refetchOnWindowFocus: false,
      },
      mutations: {
        retry: false,
      },
    },
  })

  return render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter initialEntries={[path]}>
        <Routes>
          <Route path="*" element={page} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>
  )
}

beforeEach(() => {
  vi.resetAllMocks()

  vi.mocked(marketApi.getSymbols)
    .mockResolvedValue(symbols)

  vi.mocked(marketApi.getAllAnalytics)
    .mockResolvedValue(analytics)

  vi.mocked(marketApi.getAnalytics)
    .mockResolvedValue(analytics[0])

  vi.mocked(marketApi.getTrades)
    .mockResolvedValue({
      items: [trade],
      count: 1,
      limit: 100,
    })

  vi.mocked(marketApi.getHealth)
    .mockResolvedValue(health)

  vi.mocked(marketApi.getMetrics)
    .mockResolvedValue(metrics)

  vi.mocked(marketApi.getAnomalySummary)
    .mockResolvedValue(anomalies)

  vi.mocked(marketApi.getIncidents)
    .mockResolvedValue({
      items: [incidentSummary],
      count: 1,
      limit: 20,
    })

  vi.mocked(marketApi.getIncident)
    .mockResolvedValue(incident)

  vi.mocked(marketApi.replayIncident)
    .mockResolvedValue(replay)
})

describe('Overview Page', () => {

  it('renders the overview dashboard', async () => {
    renderPage(<OverviewPage />)

    await waitFor(() => {
      expect(marketApi.getSymbols).toHaveBeenCalled()
      expect(marketApi.getAllAnalytics).toHaveBeenCalled()
      expect(marketApi.getMetrics).toHaveBeenCalled()
    })

    expect(
      await screen.findByTestId('market-chart')
    ).toBeInTheDocument()
  })

  it('requests anomaly and incident information', async () => {
    renderPage(<OverviewPage />)

    await waitFor(() => {
      expect(marketApi.getAnomalySummary)
        .toHaveBeenCalled()

      expect(marketApi.getIncidents)
        .toHaveBeenCalled()
    })
  })

  it('handles empty market data', async () => {
    vi.mocked(marketApi.getAllAnalytics)
      .mockResolvedValue([])

    vi.mocked(marketApi.getIncidents)
      .mockResolvedValue({
        items: [],
        count: 0,
        limit: 20,
      })

    renderPage(<OverviewPage />)

    await waitFor(() => {
      expect(marketApi.getAllAnalytics)
        .toHaveBeenCalled()
    })

    expect(
      await screen.findByTestId('market-chart')
    ).toBeInTheDocument()
  })
})

describe('Analytics Page', () => {

  it('renders market analytics', async () => {
    renderPage(<AnalyticsPage />)

    expect(
      screen.getByRole('heading', {
        name: 'Market Analytics',
      })
    ).toBeInTheDocument()

    expect(
      await screen.findByText('$149.50')
    ).toBeInTheDocument()
  })

  it('changes the selected stock', async () => {
    const user = userEvent.setup()

    renderPage(<AnalyticsPage />)

    await screen.findByRole('option', {
      name: 'NVDA',
    })

    await user.selectOptions(
      screen.getByRole('combobox'),
      'NVDA'
    )

    expect(
      await screen.findByText('$179.50')
    ).toBeInTheDocument()

    expect(
      screen.getByTestId('market-chart')
    ).toHaveTextContent('NVDA')

    await waitFor(() => {
      expect(marketApi.getTrades)
        .toHaveBeenCalledWith('NVDA')
    })
  })

  it('renders recent trades', async () => {
    renderPage(<AnalyticsPage />)

    expect(
      await screen.findByText('TEST')
    ).toBeInTheDocument()
  })

  it('handles missing analytics', async () => {
    vi.mocked(marketApi.getAllAnalytics)
      .mockResolvedValue([])

    renderPage(<AnalyticsPage />)

    await screen.findByRole('option', {
      name: 'AAPL',
    })

    expect(
      screen.getAllByText('—').length
    ).toBeGreaterThan(0)
  })

  it('handles empty trades', async () => {
    vi.mocked(marketApi.getTrades)
      .mockResolvedValue({
        items: [],
        count: 0,
        limit: 100,
      })

    renderPage(<AnalyticsPage />)

    expect(
      await screen.findByText(
        'No recorded trades available.'
      )
    ).toBeInTheDocument()
  })

  it('handles analytics errors', async () => {
    vi.mocked(marketApi.getAllAnalytics)
      .mockRejectedValue(new Error('API failure'))

    renderPage(<AnalyticsPage />)

    expect(
      await screen.findByText(
        'Unable to retrieve market analytics.'
      )
    ).toBeInTheDocument()
  })
})

describe('Feed Health Page', () => {

  it('renders monitored stocks', async () => {
    renderPage(<HealthPage />)

    expect(
      await screen.findByText('AAPL')
    ).toBeInTheDocument()

    expect(screen.getByText('NVDA'))
      .toBeInTheDocument()

    expect(screen.getByText('MSFT'))
      .toBeInTheDocument()
  })

  it('displays different feed health states', async () => {
    renderPage(<HealthPage />)

    expect(
      await screen.findByText('HEALTHY')
    ).toBeInTheDocument()

    expect(screen.getByText('CRITICAL'))
      .toBeInTheDocument()

    expect(screen.getByText('WARNING'))
      .toBeInTheDocument()
  })

  it('handles feed health errors', async () => {
    vi.mocked(marketApi.getHealth)
      .mockRejectedValue(new Error('API failure'))

    renderPage(<HealthPage />)

    expect(
      await screen.findByText('Feed health unavailable.')
    ).toBeInTheDocument()
  })
})

describe('Anomalies Page', () => {

  it('renders anomaly categories', async () => {
    renderPage(<AnomaliesPage />)

    expect(
      await screen.findByText('PRICE SPIKE')
    ).toBeInTheDocument()

    expect(
      screen.getByText('HIGH LATENCY')
    ).toBeInTheDocument()

    expect(
      screen.getByText('CLOCK SKEW')
    ).toBeInTheDocument()
  })

  it('renders anomaly descriptions', async () => {
    renderPage(<AnomaliesPage />)

    expect(
      await screen.findByText(
        'Unexpected movement in trade price'
      )
    ).toBeInTheDocument()
  })

  it('handles API errors', async () => {
    vi.mocked(marketApi.getAnomalySummary)
      .mockRejectedValue(new Error('API failure'))

    renderPage(<AnomaliesPage />)

    expect(
      await screen.findByText(
        'Anomaly metrics unavailable.'
      )
    ).toBeInTheDocument()
  })
})

describe('System Metrics Page', () => {

  it('renders system performance metrics', async () => {
    renderPage(<MetricsPage />)

    expect(
      screen.getByText('Events Received')
    ).toBeInTheDocument()

    expect(
      await screen.findByText('1,000')
    ).toBeInTheDocument()

    expect(
      screen.getAllByText('995').length
    ).toBeGreaterThan(0)
  })

  it('renders persistence statistics', async () => {
    renderPage(<MetricsPage />)

    expect(
      await screen.findByText('Database Persistence')
    ).toBeInTheDocument()

    await waitFor(() => {
      expect(
        screen.getAllByText('990').length
      ).toBeGreaterThan(0)
    })
  })

  it('handles metrics API errors', async () => {
    vi.mocked(marketApi.getMetrics)
      .mockRejectedValue(new Error('API failure'))

    renderPage(<MetricsPage />)

    expect(
      await screen.findByText(
        'Unable to retrieve system metrics.'
      )
    ).toBeInTheDocument()
  })
})

describe('Incident Investigation Page', () => {

  it('renders recorded incidents', async () => {
    renderPage(<IncidentsPage />)

    expect(
      await screen.findByText('PRICE_SPIKE')
    ).toBeInTheDocument()

    expect(
      screen.getByRole('button', {
        name: 'Investigate',
      })
    ).toBeInTheDocument()
  })

  it('loads incident details', async () => {
    const user = userEvent.setup()

    renderPage(<IncidentsPage />)

    await user.click(
      await screen.findByRole('button', {
        name: 'Investigate',
      })
    )

    expect(
      await screen.findByText(
        'Unexpected price movement'
      )
    ).toBeInTheDocument()

    expect(
      screen.getByText('Anomaly Metadata')
    ).toBeInTheDocument()

    expect(
      screen.getByText('8.5')
    ).toBeInTheDocument()

    expect(marketApi.getIncident)
      .toHaveBeenCalledWith('incident-1')
  })

  it('provides a link to replay an incident', async () => {
    const user = userEvent.setup()

    renderPage(<IncidentsPage />)

    await user.click(
      await screen.findByRole('button', {
        name: 'Investigate',
      })
    )

    const link = await screen.findByRole('link', {
      name: 'Open Time-Travel Debugger',
    })

    expect(link).toHaveAttribute(
      'href',
      '/replay?incidentId=incident-1'
    )
  })

  it('filters incidents by stock symbol', async () => {
    const user = userEvent.setup()

    renderPage(<IncidentsPage />)

    await screen.findByRole('option', {
      name: 'NVDA',
    })

    await user.selectOptions(
      screen.getByRole('combobox'),
      'NVDA'
    )

    await waitFor(() => {
      expect(marketApi.getIncidents)
        .toHaveBeenCalledWith(20, 'NVDA')
    })
  })

  it('handles an empty incident list', async () => {
    vi.mocked(marketApi.getIncidents)
      .mockResolvedValue({
        items: [],
        count: 0,
        limit: 20,
      })

    renderPage(<IncidentsPage />)

    expect(
      await screen.findByText('No recorded incidents.')
    ).toBeInTheDocument()
  })

  it('handles incident request errors', async () => {
    vi.mocked(marketApi.getIncidents)
      .mockRejectedValue(new Error('API failure'))

    renderPage(<IncidentsPage />)

    expect(
      await screen.findByText(
        'Unable to retrieve incidents.'
      )
    ).toBeInTheDocument()
  })
})

describe('Market Time-Travel Debugger', () => {

  function replayButton() {
    return screen.getByRole('button', {
      name: 'Execute Historical Replay',
    })
  }

  async function selectIncident() {
    const user = userEvent.setup()

    await screen.findByRole('option', {
      name: 'AAPL — PRICE_SPIKE',
    })

    await user.selectOptions(
      screen.getAllByRole('combobox')[0],
      'incident-1'
    )

    return user
  }

  it('disables replay without an incident', () => {
    renderPage(<ReplayPage />)

    expect(replayButton()).toBeDisabled()
  })

  it('defaults to instant replay', () => {
    renderPage(<ReplayPage />)

    expect(
      screen.getAllByRole('combobox')[1]
    ).toHaveValue('INSTANT')

    expect(
      screen.getByRole('spinbutton')
    ).toBeDisabled()
  })

  it('supports all three replay modes', () => {
    renderPage(<ReplayPage />)

    const mode = screen.getAllByRole('combobox')[1]

    expect(
      within(mode).getAllByRole('option')
    ).toHaveLength(3)
  })

  it('enables accelerated speed control', async () => {
    const user = userEvent.setup()

    renderPage(<ReplayPage />)

    await user.selectOptions(
      screen.getAllByRole('combobox')[1],
      'ACCELERATED'
    )

    expect(
      screen.getByRole('spinbutton')
    ).toBeEnabled()
  })

  it('disables speed control for real-time replay', async () => {
    const user = userEvent.setup()

    renderPage(<ReplayPage />)

    await user.selectOptions(
      screen.getAllByRole('combobox')[1],
      'REAL_TIME'
    )

    expect(
      screen.getByRole('spinbutton')
    ).toBeDisabled()
  })

  it('rejects speed multipliers greater than 100', async () => {
    const user = userEvent.setup()

    renderPage(<ReplayPage />)

    await selectIncident()

    await user.selectOptions(
      screen.getAllByRole('combobox')[1],
      'ACCELERATED'
    )

    fireEvent.change(
      screen.getByRole('spinbutton'),
      { target: { value: '101' } }
    )

    expect(replayButton()).toBeDisabled()
  })

  it('rejects zero replay speed', async () => {
    const user = userEvent.setup()

    renderPage(<ReplayPage />)

    await selectIncident()

    await user.selectOptions(
      screen.getAllByRole('combobox')[1],
      'ACCELERATED'
    )

    fireEvent.change(
      screen.getByRole('spinbutton'),
      { target: { value: '0' } }
    )

    expect(replayButton()).toBeDisabled()
  })

  it('executes instant replay', async () => {
    renderPage(<ReplayPage />)

    const user = await selectIncident()

    await user.click(replayButton())

    await waitFor(() => {
      expect(marketApi.replayIncident)
        .toHaveBeenCalledWith('incident-1', {
          mode: 'INSTANT',
          speedMultiplier: 1,
        })
    })
  })

  it('executes accelerated replay', async () => {
    renderPage(<ReplayPage />)

    const user = await selectIncident()

    await user.selectOptions(
      screen.getAllByRole('combobox')[1],
      'ACCELERATED'
    )

    fireEvent.change(
      screen.getByRole('spinbutton'),
      { target: { value: '10' } }
    )

    await user.click(replayButton())

    await waitFor(() => {
      expect(marketApi.replayIncident)
        .toHaveBeenCalledWith('incident-1', {
          mode: 'ACCELERATED',
          speedMultiplier: 10,
        })
    })
  })

  it('displays successful replay verification', async () => {
    renderPage(<ReplayPage />)

    const user = await selectIncident()

    await user.click(replayButton())

    expect(
      await screen.findByText(
        'Original anomaly reproduced'
      )
    ).toBeInTheDocument()

    expect(
      screen.getByText('Replay Differences')
    ).toBeInTheDocument()

    expect(
      screen.getByText(
        'No differences reported by the comparator.'
      )
    ).toBeInTheDocument()
  })

  it('displays unsuccessful anomaly reproduction', async () => {
    vi.mocked(marketApi.replayIncident)
      .mockResolvedValue({
        ...replay,
        originalAnomalyReproduced: false,
        exactMatch: false,
        matchLevel: 'NONE',
        differences: [
          'Original anomaly was not detected',
        ],
        detectedAnomalies: [],
      })

    renderPage(<ReplayPage />)

    const user = await selectIncident()

    await user.click(replayButton())

    expect(
      await screen.findByText(
        'Original anomaly not reproduced'
      )
    ).toBeInTheDocument()

    expect(
      screen.getByText(
        'Original anomaly was not detected'
      )
    ).toBeInTheDocument()
  })

  it('handles replay execution failures', async () => {
    vi.mocked(marketApi.replayIncident)
      .mockRejectedValue(new Error('Replay timeout'))

    renderPage(<ReplayPage />)

    const user = await selectIncident()

    await user.click(replayButton())

    expect(
      await screen.findByText(
        'Replay failed: Replay timeout'
      )
    ).toBeInTheDocument()
  })

  it('loads incident from URL parameters', async () => {
    renderPage(
      <ReplayPage />,
      '/replay?incidentId=incident-1'
    )

    await waitFor(() => {
      expect(marketApi.getIncident)
        .toHaveBeenCalledWith('incident-1')
    })
  })

  it('handles an empty incident database', async () => {
    vi.mocked(marketApi.getIncidents)
      .mockResolvedValue({
        items: [],
        count: 0,
        limit: 20,
      })

    renderPage(<ReplayPage />)

    expect(
      await screen.findByText(
        'No recorded incidents are currently available.'
      )
    ).toBeInTheDocument()

    expect(replayButton()).toBeDisabled()
  })
})

describe('Application Routing', () => {

  it('renders the application and navigation', () => {
    window.history.replaceState({}, '', '/')

    render(<App />)

    expect(
      screen.getByText('MarketPulse')
    ).toBeInTheDocument()

    expect(
      screen.getAllByRole('link').length
    ).toBeGreaterThanOrEqual(7)
  })
})