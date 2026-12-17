import { Radio, CheckCircle2, AlertTriangle } from 'lucide-react'

import { useFeedHealth } from '../hooks/useMarketData'
import MetricCard from '../components/MetricCard'

export default function HealthPage() {
  const { data, isLoading, isError } = useFeedHealth()

  const healthy = data?.filter(
    item => item.health === 'HEALTHY'
  ).length

  const color = (status: string) => {
    if (status === 'HEALTHY') return 'text-emerald-400'
    if (status === 'CRITICAL') return 'text-red-400'
    return 'text-amber-400'
  }

  return (
    <div className="space-y-6">

      <div>
        <h1 className="text-2xl font-bold text-white">
          Feed Health
        </h1>

        <p className="mt-1 text-sm text-slate-400">
          Market data feed monitoring
        </p>
      </div>

      <div className="grid gap-4 md:grid-cols-3">

        <MetricCard
          title="Monitored Symbols"
          value={data?.length ?? '—'}
          icon={Radio}
        />

        <MetricCard
          title="Healthy Feeds"
          value={healthy ?? '—'}
          icon={CheckCircle2}
          color="text-emerald-400"
        />

        <MetricCard
          title="Non-Healthy Feeds"
          value={data ? data.length - (healthy ?? 0) : '—'}
          icon={AlertTriangle}
          color="text-amber-400"
        />

      </div>

      {isLoading && (
        <p className="text-slate-400">Loading feed health...</p>
      )}

      {isError && (
        <p className="text-red-400">Feed health unavailable.</p>
      )}

      <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">

        {data?.map(feed => (
          <div
            key={feed.symbol}
            className="rounded-xl border border-slate-800
                       bg-[#111827] p-6"
          >

            <div className="flex items-center justify-between">
              <h2 className="text-xl font-bold text-white">
                {feed.symbol}
              </h2>

              <Radio className={color(feed.health)} />
            </div>

            <div className="mt-5 flex items-center gap-2">
              <span
                className={`h-2 w-2 rounded-full bg-current
                            ${color(feed.health)}`}
              />

              <span className={color(feed.health)}>
                {feed.health}
              </span>
            </div>

            <p className="mt-4 text-xs text-slate-500">
              Backend-reported feed status
            </p>

          </div>
        ))}

      </div>

    </div>
  )
}