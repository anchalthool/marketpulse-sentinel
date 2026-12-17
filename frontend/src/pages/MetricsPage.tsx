import { useEffect, useRef, useState } from 'react'

import {
  Activity,
  Zap,
  Database,
  AlertTriangle,
  Cpu,
  Layers,
} from 'lucide-react'

import {
  ResponsiveContainer,
  LineChart,
  Line,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
} from 'recharts'

import { useMetrics } from '../hooks/useMarketData'
import MetricCard from '../components/MetricCard'
import Panel from '../components/Panel'

interface ThroughputPoint {
  time: string
  throughput: number
}

export default function MetricsPage() {
  const metrics = useMetrics()

  const [history, setHistory] =
    useState<ThroughputPoint[]>([])

  const previous = useRef<{
    processed: number
    time: number
  } | null>(null)

  const market = metrics.data?.market
  const persistence = metrics.data?.persistence

  const processed = market?.processed
  const updatedAt = metrics.dataUpdatedAt

  useEffect(() => {
    if (processed === undefined || !updatedAt) return

    const now = updatedAt
    const old = previous.current

    previous.current = { processed, time: now }

    if (!old || now <= old.time) return

    // Counter reset after application restart.
    if (processed < old.processed) {
      setHistory([])
      return
    }

    const elapsed = (now - old.time) / 1000

    const throughput =
      (processed - old.processed) / elapsed

    setHistory(items => [
      ...items,
      {
        time: new Date(now).toLocaleTimeString(),
        throughput: Math.round(throughput * 100) / 100,
      },
    ].slice(-60))

  }, [processed, updatedAt])

  const currentThroughput =
    history[history.length - 1]?.throughput

  const format = (value?: number) =>
    value === undefined ? '—' : value.toLocaleString()

  return (
    <div className="space-y-6">

      <div>
        <h1 className="text-2xl font-bold text-white">
          System Metrics
        </h1>

        <p className="mt-1 text-sm text-slate-400">
          Concurrent processing and persistence performance
        </p>
      </div>

      {metrics.isError && (
        <p className="text-red-400">
          Unable to retrieve system metrics.
        </p>
      )}

      <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">

        <MetricCard
          title="Events Received"
          value={format(market?.received)}
          icon={Activity}
        />

        <MetricCard
          title="Events Processed"
          value={format(market?.processed)}
          icon={Zap}
          color="text-emerald-400"
        />

        <MetricCard
          title="Observed Throughput"
          value={currentThroughput === undefined
            ? '—'
            : `${format(currentThroughput)}/s`}
          icon={Cpu}
        />

        <MetricCard
          title="Rejected Events"
          value={format(market?.rejected)}
          icon={AlertTriangle}
          color="text-red-400"
        />

        <MetricCard
          title="Persisted Trades"
          value={format(persistence?.inserted)}
          icon={Database}
          color="text-violet-400"
        />

        <MetricCard
          title="Database Batches"
          value={format(persistence?.batches)}
          icon={Layers}
        />

      </div>

      <Panel title="Processing Throughput — Recent Samples">

        <ResponsiveContainer width="100%" height={320}>

          <LineChart data={history}>

            <CartesianGrid
              stroke="#1e293b"
              strokeDasharray="3 3"
            />

            <XAxis
              dataKey="time"
              stroke="#64748b"
              fontSize={10}
            />

            <YAxis
              stroke="#64748b"
              domain={[0, 'auto']}
            />

            <Tooltip
              contentStyle={{
                backgroundColor: '#111827',
                border: '1px solid #334155',
              }}
            />

            <Line
              type="linear"
              dataKey="throughput"
              name="Events/sec"
              stroke="#22d3ee"
              strokeWidth={2}
              dot={false}
              isAnimationActive={false}
            />

          </LineChart>
        </ResponsiveContainer>

      </Panel>

      <div className="grid gap-6 xl:grid-cols-2">

        <Panel title="Event Processing">
          {[
            ['Received', market?.received],
            ['Published', market?.published],
            ['Processed', market?.processed],
            ['Rejected', market?.rejected],
            ['Failed', market?.failed],
          ].map(([label, value]) => (
            <div
              key={String(label)}
              className="flex justify-between
                         border-b border-slate-800 py-3"
            >
              <span className="text-slate-400">{label}</span>
              <span className="font-mono">{value ?? '—'}</span>
            </div>
          ))}
        </Panel>

        <Panel title="Database Persistence">
          {[
            ['Inserted', persistence?.inserted],
            ['Duplicates', persistence?.duplicates],
            ['Unknown', persistence?.unknown],
            ['Rejected', persistence?.rejected],
            ['Failed', persistence?.failed],
            ['Batches', persistence?.batches],
          ].map(([label, value]) => (
            <div
              key={String(label)}
              className="flex justify-between
                         border-b border-slate-800 py-3"
            >
              <span className="text-slate-400">{label}</span>
              <span className="font-mono">{value ?? '—'}</span>
            </div>
          ))}
        </Panel>

      </div>

    </div>
  )
}