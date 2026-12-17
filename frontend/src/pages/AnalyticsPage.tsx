import { useState } from 'react'
import { Activity, TrendingUp, BarChart3, Layers } from 'lucide-react'

import {
  useSymbols,
  useAnalytics,
  useTrades,
} from '../hooks/useMarketData'

import MarketChart from '../components/MarketChart'
import MetricCard from '../components/MetricCard'
import Panel from '../components/Panel'

export default function AnalyticsPage() {
  const [selected, setSelected] = useState('')

  const symbols = useSymbols()
  const analytics = useAnalytics()

  const symbol =
    selected || symbols.data?.[0]?.symbol || ''

  const trades = useTrades(symbol)

  const stock = analytics.data?.find(
    item => item.symbol === symbol
  )

  const price = (value?: number | null) =>
    value == null
      ? '—'
      : `$${Number(value).toFixed(2)}`

  const number = (value?: number | null) =>
    value == null
      ? '—'
      : Number(value).toLocaleString()

  return (
    <div className="space-y-6">

      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-white">
            Market Analytics
          </h1>

          <p className="mt-1 text-sm text-slate-400">
            Trade analytics and financial indicators
          </p>
        </div>

        <select
          value={symbol}
          onChange={e => setSelected(e.target.value)}
          className="rounded-lg border border-slate-700
                     bg-slate-800 px-4 py-2"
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

      {(symbols.isError || analytics.isError) && (
        <p className="text-red-400">
          Unable to retrieve market analytics.
        </p>
      )}

      <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-4">

        <MetricCard
          title="Last Price"
          value={price(stock?.lastPrice)}
          icon={TrendingUp}
        />

        <MetricCard
          title="VWAP"
          value={price(stock?.vwap)}
          icon={Activity}
          color="text-emerald-400"
        />

        <MetricCard
          title="Total Volume"
          value={number(stock?.totalVolume)}
          icon={BarChart3}
          color="text-violet-400"
        />

        <MetricCard
          title="Trade Count"
          value={number(stock?.tradeCount)}
          icon={Layers}
          color="text-amber-400"
        />

      </div>

      <Panel title={`${symbol || 'Market'} — Price Chart`}>
        <MarketChart symbol={symbol} />
      </Panel>

      <div className="grid gap-6 xl:grid-cols-2">

        <Panel title="Moving Averages">
          {[
            ['SMA 20', price(stock?.sma20)],
            ['SMA 50', price(stock?.sma50)],
            ['SMA 200', price(stock?.sma200)],
          ].map(([label, value]) => (
            <div
              key={label}
              className="flex justify-between border-b
                         border-slate-800 py-4"
            >
              <span className="text-slate-400">{label}</span>
              <span className="font-mono text-cyan-400">
                {value}
              </span>
            </div>
          ))}
        </Panel>

        <Panel title="Volatility & Price Range">
          {[
            ['Rolling High', price(stock?.rollingHigh)],
            ['Rolling Low', price(stock?.rollingLow)],
            ['Rolling Range', price(stock?.rollingRange)],
            [
              'Volatility',
              stock?.volatility == null
                ? '—'
                : stock.volatility.toFixed(6),
            ],
          ].map(([label, value]) => (
            <div
              key={label}
              className="flex justify-between border-b
                         border-slate-800 py-4"
            >
              <span className="text-slate-400">{label}</span>
              <span className="font-mono">{value}</span>
            </div>
          ))}
        </Panel>

      </div>

      <Panel title="Recent Trades">

        {trades.isPending && symbol && (
          <p className="text-slate-400">Loading trades...</p>
        )}

        {trades.isError && (
          <p className="text-red-400">Unable to load trades.</p>
        )}

        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">

            <thead className="text-slate-500">
              <tr>
                <th className="pb-4">Time</th>
                <th className="pb-4">Exchange</th>
                <th className="pb-4">Price</th>
                <th className="pb-4">Quantity</th>
                <th className="pb-4">Notional</th>
                <th className="pb-4">Delay</th>
              </tr>
            </thead>

            <tbody>
              {trades.data?.items.map((trade, index) => (
                <tr
                  key={`${trade.tradeId}-${index}`}
                  className="border-t border-slate-800"
                >
                  <td className="py-3">
                    {new Date(trade.eventTime)
                      .toLocaleTimeString()}
                  </td>

                  <td>{trade.exchange}</td>
                  <td className="text-emerald-400">
                    {price(trade.price)}
                  </td>
                  <td>{number(trade.quantity)}</td>
                  <td>{price(trade.notionalValue)}</td>
                  <td>{trade.observedDelayMillis} ms</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        {trades.data?.items.length === 0 && (
          <p className="py-6 text-slate-500">
            No recorded trades available.
          </p>
        )}

      </Panel>
    </div>
  )
}