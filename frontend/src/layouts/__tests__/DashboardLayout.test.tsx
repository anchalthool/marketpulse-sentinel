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

import {
  MemoryRouter,
  Routes,
  Route,
} from 'react-router-dom'

import {
  QueryClient,
  QueryClientProvider,
} from '@tanstack/react-query'

import axios from 'axios'

import DashboardLayout from '../DashboardLayout'

beforeEach(() => {
  vi.spyOn(axios, 'get').mockResolvedValue({
    data: {
      status: 'UP',
    },
  })
})

function renderLayout(path = '/') {

  const queryClient = new QueryClient({
    defaultOptions: {
      queries: {
        retry: false,
        gcTime: 0,
      },
    },
  })

  return render(
    <QueryClientProvider client={queryClient}>

      <MemoryRouter initialEntries={[path]}>

        <Routes>
          <Route element={<DashboardLayout />}>

            <Route
              index
              element={<div>Overview Content</div>}
            />

            <Route
              path="analytics"
              element={<div>Analytics Content</div>}
            />

            <Route
              path="replay"
              element={<div>Replay Content</div>}
            />

          </Route>
        </Routes>

      </MemoryRouter>

    </QueryClientProvider>
  )
}

describe('Dashboard Layout', () => {

  it('renders application branding', () => {
    renderLayout()

    expect(
      screen.getByText('MarketPulse')
    ).toBeInTheDocument()

    expect(
      screen.getByText('SENTINEL')
    ).toBeInTheDocument()
  })

  it('renders all seven navigation links', () => {
    renderLayout()

    expect(
      screen.getAllByRole('link')
    ).toHaveLength(7)
  })

  it('highlights the active navigation link', () => {
    renderLayout('/analytics')

    expect(
      screen.getByRole('link', {
        name: 'Market Analytics',
      })
    ).toHaveAttribute('aria-current', 'page')

    expect(
      screen.getByText('Analytics Content')
    ).toBeInTheDocument()
  })

  it('navigates to the replay page', async () => {
    const user = userEvent.setup()

    renderLayout()

    await user.click(
      screen.getByRole('link', {
        name: 'Time Travel',
      })
    )

    expect(
      screen.getByText('Replay Content')
    ).toBeInTheDocument()
  })

  it('reports an available backend', async () => {
    renderLayout()

    expect(
      await screen.findByText('Backend Online')
    ).toBeInTheDocument()
  })

  it('reports an unavailable backend', async () => {
    vi.mocked(axios.get).mockRejectedValue(
      new Error('Connection refused')
    )

    renderLayout()

    expect(
      await screen.findByText('Backend Unavailable')
    ).toBeInTheDocument()
  })

  it('reports an unhealthy backend', async () => {
    vi.mocked(axios.get).mockResolvedValue({
      data: {
        status: 'DOWN',
      },
    })

    renderLayout()

    expect(
      await screen.findByText('Backend Unavailable')
    ).toBeInTheDocument()
  })
})