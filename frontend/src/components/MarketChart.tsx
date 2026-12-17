import { useEffect, useRef, useState } from 'react'

import {
  createChart,
  CandlestickSeries,
  ColorType,
} from 'lightweight-charts'

import type {
  IChartApi,
  ISeriesApi,
} from 'lightweight-charts'

import { useTrades } from '../hooks/useMarketData'
import { aggregateCandles } from '../utils/candles'

export default function MarketChart({
  symbol,
}: {
  symbol: string
}) {

  const containerRef = useRef<HTMLDivElement>(null)

  const chartRef = useRef<IChartApi | null>(null)

  const seriesRef =
    useRef<ISeriesApi<'Candlestick'> | null>(null)

  const [interval, setIntervalSeconds] = useState(60)

  const { data, isLoading, isError } = useTrades(symbol)

  useEffect(() => {

    if (!containerRef.current) return

    const chart = createChart(containerRef.current, {
      autoSize: true,
      height: 350,

      layout: {
        background: {
          type: ColorType.Solid,
          color: '#111827',
        },
        textColor: '#94a3b8',
      },

      grid: {
        vertLines: { color: '#1e293b' },
        horzLines: { color: '#1e293b' },
      },

      timeScale: {
        timeVisible: true,
        secondsVisible: false,
        borderColor: '#334155',
      },

      rightPriceScale: {
        borderColor: '#334155',
      },
    })

    const series = chart.addSeries(
      CandlestickSeries,
      {
        upColor: '#22c55e',
        downColor: '#ef4444',

        borderVisible: false,

        wickUpColor: '#22c55e',
        wickDownColor: '#ef4444',
      }
    )

    chartRef.current = chart
    seriesRef.current = series

    return () => {
      chart.remove()
      chartRef.current = null
      seriesRef.current = null
    }

  }, [])

  useEffect(() => {

    const candles = aggregateCandles(
      data?.items ?? [],
      interval,
    )

    seriesRef.current?.setData(candles)

    if (candles.length) {
      chartRef.current?.timeScale().fitContent()
    }

  }, [data, interval, symbol])

  return (
    <div>

      <div className="mb-4 flex gap-2">

        {[
          { label: '1m', value: 60 },
          { label: '5m', value: 300 },
          { label: '15m', value: 900 },
        ].map(item => (

          <button
            key={item.value}
            onClick={() =>
              setIntervalSeconds(item.value)
            }
            className={`rounded-md px-3 py-1.5 text-xs ${
              interval === item.value
                ? 'bg-cyan-500/20 text-cyan-400'
                : 'bg-slate-800 text-slate-400'
            }`}
          >
            {item.label}
          </button>

        ))}

      </div>

      <div className="relative">

        <div
          ref={containerRef}
          className="h-[350px] w-full"
        />

        {(isLoading ||
          isError ||
          !data?.items.length) && (

          <div className="absolute inset-0 flex
                          items-center justify-center
                          bg-[#111827]/90
                          text-sm text-slate-400">

            {isLoading
              ? 'Loading trades...'
              : isError
                ? 'Unable to retrieve trades'
                : `No recorded trades for ${symbol || 'selected symbol'}`}

          </div>

        )}

      </div>

    </div>
  )
}