import { ShieldAlert, AlertOctagon } from 'lucide-react'

import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
} from 'recharts'

import { useAnomalies } from '../hooks/useMarketData'
import MetricCard from '../components/MetricCard'
import Panel from '../components/Panel'

const descriptions: Record<string, string> = {
  STALE_FEED: 'Market feed has stopped updating',
  OUT_OF_ORDER_EVENT: 'Event timestamps arrive out of order',
  PRICE_SPIKE: 'Unexpected movement in trade price',
  HIGH_LATENCY: 'Excessive market event delivery delay',
  DUPLICATE_TRADE: 'Repeated trade identifier detected',
  FEED_DISCONNECTED: 'Market data connection interrupted',
  CLOCK_SKEW: 'Unexpected timestamp difference',
  QUEUE_OVERFLOW: 'Event queue capacity exceeded',
}

export default function AnomaliesPage() {
  const { data, isLoading, isError } = useAnomalies()

  const counts = Object.entries(
    data?.countsByType ?? {}
  ).map(([type, count]) => ({
    type,
    name: type.replaceAll('_', ' '),
    count,
  }))

  return (
    <div className="space-y-6">

      <div>
        <h1 className="text-2xl font-bold text-white">
          Anomaly Monitoring
        </h1>

        <p className="mt-1 text-sm text-slate-400">
          Market integrity and abnormal event detection
        </p>
      </div>

      {isLoading && <p>Loading anomaly metrics...</p>}

      {isError && (
        <p className="text-red-400">
          Anomaly metrics unavailable.
        </p>
      )}

      <div className="grid gap-4 md:grid-cols-2">

        <MetricCard
          title="Total Anomalies"
          value={data?.totalAnomalies ?? '—'}
          icon={ShieldAlert}
          color="text-amber-400"
        />

        <MetricCard
          title="Critical Anomalies"
          value={data?.criticalAnomalies ?? '—'}
          icon={AlertOctagon}
          color="text-red-400"
        />

      </div>

      <Panel title="Anomaly Distribution">

        <ResponsiveContainer width="100%" height={350}>
          <BarChart data={counts} layout="vertical">

            <CartesianGrid
              stroke="#1e293b"
              strokeDasharray="3 3"
            />

            <XAxis
              type="number"
              stroke="#64748b"
              allowDecimals={false}
            />

            <YAxis
              type="category"
              dataKey="name"
              width={160}
              stroke="#94a3b8"
              fontSize={11}
            />

            <Tooltip
              contentStyle={{
                backgroundColor: '#111827',
                border: '1px solid #334155',
              }}
            />

            <Bar
              dataKey="count"
              fill="#f59e0b"
              radius={[0, 4, 4, 0]}
              isAnimationActive={false}
            />

          </BarChart>
        </ResponsiveContainer>

      </Panel>

      <Panel title="Detection Categories">

        {counts.map(item => (
          <div
            key={item.type}
            className="flex items-center justify-between
                       border-b border-slate-800 py-4"
          >
            <div>
              <h3 className="font-medium text-white">
                {item.name}
              </h3>

              <p className="mt-1 text-xs text-slate-500">
                {descriptions[item.type] ?? 'Market anomaly'}
              </p>
            </div>

            <span
              className={`font-mono text-lg ${
                item.count > 0
                  ? 'text-amber-400'
                  : 'text-slate-400'
              }`}
            >
              {item.count}
            </span>
          </div>
        ))}

      </Panel>
    </div>
  )
}