import { useState } from 'react'

import {
  Activity,
  Database,
  ShieldAlert,
  Zap,
} from 'lucide-react'

import MetricCard from '../components/MetricCard'
import MarketChart from '../components/MarketChart'

import {
  useSymbols,
  useAnalytics,
  useMetrics,
  useAnomalies,
  useIncidents,
} from '../hooks/useMarketData'

export default function OverviewPage() {

  const [selectedSymbol, setSelectedSymbol] = useState('')

  const symbols = useSymbols()
  const analytics = useAnalytics()
  const metrics = useMetrics()
  const anomalies = useAnomalies()
  const incidents = useIncidents()

  const symbol =
    selectedSymbol || symbols.data?.[0]?.symbol || ''

  const market = metrics.data?.market
  const persistence = metrics.data?.persistence

  const format = (value?: number) =>
    value === undefined ? '—' : value.toLocaleString()

  const hasError = [
    symbols,
    analytics,
    metrics,
    anomalies,
    incidents,
  ].some(query => query.isError)

  return (
    <div className="space-y-6">

      <div>
        <h1 className="text-2xl font-bold text-white">
          Market Overview
        </h1>

        <p className="mt-1 text-sm text-slate-400">
          Market surveillance and system intelligence
        </p>
      </div>

      {hasError && (
        <div className="rounded-lg border border-red-900
                        bg-red-950/30 p-4 text-red-400">
          Some backend requests failed.
          Check API configuration and server connectivity.
        </div>
      )}

      <div className="grid gap-4 md:grid-cols-2
                      xl:grid-cols-4">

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
          title="Total Anomalies"
          value={format(anomalies.data?.totalAnomalies)}
          icon={ShieldAlert}
          color="text-amber-400"
        />

        <MetricCard
          title="Persisted Trades"
          value={format(persistence?.inserted)}
          icon={Database}
          color="text-violet-400"
        />

      </div>

      <div className="grid gap-6 xl:grid-cols-3">

        <section className="rounded-xl border
                            border-slate-800 bg-[#111827]
                            p-6 xl:col-span-2">

          <div className="mb-6 flex items-center
                          justify-between">

            <h2 className="font-semibold text-white">
              Market Activity
            </h2>

            <select
              value={symbol}
              onChange={e => setSelectedSymbol(e.target.value)}
              className="rounded-lg border border-slate-700
                         bg-slate-800 px-3 py-2 text-sm"
            >
              {!symbols.data?.length && (
                <option value="">No symbols</option>
              )}

              {symbols.data?.map(item => (
                <option key={item.symbol} value={item.symbol}>
                  {item.symbol}
                </option>
              ))}
            </select>

          </div>

          <MarketChart symbol={symbol} />

        </section>

        <section className="rounded-xl border
                            border-slate-800 bg-[#111827] p-6">

          <h2 className="mb-5 font-semibold text-white">
            Watchlist
          </h2>

          {symbols.data?.map(item => {

            const stock = analytics.data?.find(
              a => a.symbol === item.symbol
            )

            return (
              <button
                key={item.symbol}
                onClick={() => setSelectedSymbol(item.symbol)}
                className="flex w-full items-center
                           justify-between border-b
                           border-slate-800 py-4
                           hover:text-cyan-400"
              >
                <span className="font-medium">
                  {item.symbol}
                </span>

                <span className="tabular-nums">
                  {stock?.lastPrice != null
                    ? `$${Number(stock.lastPrice).toFixed(2)}`
                    : '—'}
                </span>
              </button>
            )
          })}

        </section>

      </div>

      <section className="rounded-xl border
                          border-slate-800 bg-[#111827] p-6">

        <h2 className="mb-5 font-semibold text-white">
          Recent Market Incidents
        </h2>

        <div className="overflow-x-auto">

          <table className="w-full text-left text-sm">

            <thead className="text-slate-500">
              <tr>
                <th className="pb-4">Symbol</th>
                <th className="pb-4">Anomaly</th>
                <th className="pb-4">Severity</th>
                <th className="pb-4">Status</th>
                <th className="pb-4">Events</th>
              </tr>
            </thead>

            <tbody>
              {incidents.data?.items.map(incident => (
                <tr
                  key={incident.incidentId}
                  className="border-t border-slate-800"
                >
                  <td className="py-4">{incident.symbol}</td>
                  <td>{incident.triggerType}</td>
                  <td className="text-amber-400">
                    {incident.severity}
                  </td>
                  <td>{incident.status}</td>
                  <td>{incident.eventCount}</td>
                </tr>
              ))}
            </tbody>

          </table>

          {incidents.data?.items.length === 0 && (
            <p className="py-6 text-slate-500">
              No recorded incidents
            </p>
          )}

        </div>

      </section>

    </div>
  )
}