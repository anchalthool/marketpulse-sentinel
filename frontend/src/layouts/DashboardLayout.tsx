import { NavLink, Outlet } from 'react-router-dom'

import {
  Activity,
  LayoutDashboard,
  ChartCandlestick,
  ShieldAlert,
  History,
  Database,
  Gauge,
  Radio,
} from 'lucide-react'

import { useQuery } from '@tanstack/react-query'
import axios from 'axios'

const navigation = [
  { name: 'Overview', path: '/', icon: LayoutDashboard },
  { name: 'Market Analytics', path: '/analytics', icon: ChartCandlestick },
  { name: 'Feed Health', path: '/health', icon: Radio },
  { name: 'Anomalies', path: '/anomalies', icon: ShieldAlert },
  { name: 'Incidents', path: '/incidents', icon: Database },
  { name: 'Time Travel', path: '/replay', icon: History },
  { name: 'System Metrics', path: '/metrics', icon: Gauge },
]

export default function DashboardLayout() {

  const backend = useQuery({
    queryKey: ['backend-status'],

    queryFn: async () => {
      const response = await axios.get<{
        status: string
      }>('/actuator/health', {
        timeout: 5000,
      })

      return response.data
    },

    refetchInterval: 5000,
    retry: false,
  })

  const backendOnline =
    !backend.isError &&
    backend.data?.status === 'UP'

  const statusColor = backend.isPending
    ? 'text-amber-400'
    : backendOnline
      ? 'text-emerald-400'
      : 'text-red-400'

  const indicatorColor = backend.isPending
    ? 'bg-amber-400'
    : backendOnline
      ? 'bg-emerald-400'
      : 'bg-red-400'

  const statusText = backend.isPending
    ? 'Connecting to backend'
    : backendOnline
      ? 'Backend Online'
      : 'Backend Unavailable'

  return (
    <div className="min-h-screen bg-[#0b1120] text-slate-200">

      <aside className="fixed inset-y-0 left-0 w-64 border-r
                        border-slate-800 bg-[#0f172a]">

        <div className="flex items-center gap-3 p-6">
          <Activity className="text-cyan-400" size={30} />

          <div>
            <h1 className="font-bold text-lg text-white">
              MarketPulse
            </h1>

            <p className="text-xs text-slate-400">
              SENTINEL
            </p>
          </div>
        </div>

        <div className="px-4 py-4">

          <p className="mb-4 px-3 text-xs font-semibold
                        tracking-widest text-slate-500">
            WORKSPACE
          </p>

          <nav className="space-y-2">

            {navigation.map(({ name, path, icon: Icon }) => (
              <NavLink
                key={path}
                to={path}
                end={path === '/'}
                className={({ isActive }) =>
                  `flex items-center gap-3 rounded-lg
                   px-4 py-3 text-sm transition-colors ${
                    isActive
                      ? 'bg-cyan-500/10 text-cyan-400'
                      : 'text-slate-400 hover:bg-slate-800 hover:text-white'
                  }`
                }
              >
                <Icon size={19} />
                {name}
              </NavLink>
            ))}

          </nav>
        </div>

        <div className="absolute bottom-0 w-full border-t
                        border-slate-800 p-5">

          <p className="text-xs text-slate-500">
            MARKET SURVEILLANCE PLATFORM
          </p>

          <p className="mt-2 text-xs text-slate-400">
            Version 1.0.0
          </p>

        </div>
      </aside>

      <main className="ml-64">

        <header className="flex h-16 items-center
                           justify-between border-b
                           border-slate-800 bg-[#0f172a] px-8">

          <div>
            <span className="text-sm text-slate-400">
              Market Intelligence Terminal
            </span>
          </div>

          <div
            className="flex items-center gap-2 text-sm"
            role="status"
            aria-live="polite"
          >

            <span
              className={`h-2 w-2 rounded-full ${indicatorColor}`}
            />

            <span className={statusColor}>
              {statusText}
            </span>

          </div>

        </header>

        <div className="p-8">
          <Outlet />
        </div>

      </main>
    </div>
  )
}