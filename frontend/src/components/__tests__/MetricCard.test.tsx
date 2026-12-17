import {
  describe,
  it,
  expect,
} from 'vitest'

import {
  render,
  screen,
} from '@testing-library/react'

import { Activity } from 'lucide-react'

import MetricCard from '../MetricCard'

describe('MetricCard', () => {

  it('renders the metric title', () => {

    render(
      <MetricCard
        title="Processed Events"
        value={1000}
        icon={Activity}
      />
    )

    expect(
      screen.getByText('Processed Events')
    ).toBeInTheDocument()
  })

  it('renders a formatted metric value', () => {

    render(
      <MetricCard
        title="Throughput"
        value="50,000/s"
        icon={Activity}
      />
    )

    expect(
      screen.getByText('50,000/s')
    ).toBeInTheDocument()
  })

  it('renders zero correctly', () => {

    render(
      <MetricCard
        title="Rejected Events"
        value={0}
        icon={Activity}
      />
    )

    expect(
      screen.getByText('0')
    ).toBeInTheDocument()
  })

  it('renders an unavailable metric', () => {

    render(
      <MetricCard
        title="Last Price"
        value="—"
        icon={Activity}
      />
    )

    expect(
      screen.getByText('—')
    ).toBeInTheDocument()
  })

  it('renders an optional subtitle', () => {

    render(
      <MetricCard
        title="Throughput"
        value={100}
        subtitle="Events per second"
        icon={Activity}
      />
    )

    expect(
      screen.getByText('Events per second')
    ).toBeInTheDocument()
  })
})