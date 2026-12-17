import { useState } from 'react'
import { Link } from 'react-router-dom'
import { History, ShieldAlert } from 'lucide-react'

import {
  useIncidents,
  useIncident,
  useSymbols,
} from '../hooks/useMarketData'

import Panel from '../components/Panel'

export default function IncidentsPage() {
  const [symbol, setSymbol] = useState('')
  const [selectedId, setSelectedId] = useState('')

  const symbols = useSymbols()
  const incidents = useIncidents(symbol || undefined)
  const incident = useIncident(selectedId)

  const detail = incident.data

  return (
    <div className="space-y-6">

      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-white">
            Incident Investigation
          </h1>

          <p className="mt-1 text-sm text-slate-400">
            Investigate captured market anomalies and trade events
          </p>
        </div>

        <select
          value={symbol}
          onChange={e => {
            setSymbol(e.target.value)
            setSelectedId('')
          }}
          className="rounded-lg border border-slate-700
                     bg-slate-800 px-4 py-2"
        >
          <option value="">All Symbols</option>

          {symbols.data?.map(item => (
            <option key={item.symbol} value={item.symbol}>
              {item.symbol}
            </option>
          ))}
        </select>
      </div>

      <Panel title="Recorded Incidents">

        {incidents.isLoading && (
          <p>Loading incidents...</p>
        )}

        {incidents.isError && (
          <p className="text-red-400">
            Unable to retrieve incidents.
          </p>
        )}

        {incidents.data?.items.length === 0 && (
          <div className="flex flex-col items-center py-12
                          text-slate-500">
            <ShieldAlert size={32} className="mb-4" />
            No recorded incidents.
          </div>
        )}

        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">

            <thead className="text-slate-500">
              <tr>
                <th className="pb-4">Symbol</th>
                <th className="pb-4">Trigger</th>
                <th className="pb-4">Severity</th>
                <th className="pb-4">Status</th>
                <th className="pb-4">Events</th>
                <th className="pb-4">Action</th>
              </tr>
            </thead>

            <tbody>
              {incidents.data?.items.map(item => (
                <tr
                  key={item.incidentId}
                  className={`border-t border-slate-800 ${
                    selectedId === item.incidentId
                      ? 'bg-cyan-500/5'
                      : ''
                  }`}
                >
                  <td className="py-4 font-medium">
                    {item.symbol}
                  </td>

                  <td>{item.triggerType}</td>

                  <td className={
                    item.severity === 'CRITICAL'
                      ? 'text-red-400'
                      : 'text-amber-400'
                  }>
                    {item.severity}
                  </td>

                  <td>{item.status}</td>
                  <td>{item.eventCount}</td>

                  <td>
                    <button
                      onClick={() =>
                        setSelectedId(item.incidentId)
                      }
                      className="rounded-md bg-cyan-500/10
                                 px-3 py-2 text-cyan-400"
                    >
                      Investigate
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>

          </table>
        </div>
      </Panel>

      {selectedId && incident.isLoading && (
        <p>Loading incident details...</p>
      )}

      {incident.isError && (
        <p className="text-red-400">
          Unable to load incident details.
        </p>
      )}

      {detail && (
        <>
          <Panel title={`Incident Details — ${detail.symbol}`}>

            <div className="grid gap-4 md:grid-cols-3">

              {[
                ['Incident ID', detail.incidentId],
                ['Status', detail.status],
                ['Trigger', detail.trigger.type],
                ['Severity', detail.trigger.severity],
                ['Capture Start', detail.captureStart],
                ['Capture End', detail.captureEnd],
              ].map(([label, value]) => (
                <div
                  key={label}
                  className="rounded-lg bg-slate-800/50 p-4"
                >
                  <p className="text-xs text-slate-500">
                    {label}
                  </p>

                  <p className="mt-2 break-all text-sm">
                    {value}
                  </p>
                </div>
              ))}

            </div>

            <p className="mt-5 text-sm text-slate-300">
              {detail.trigger.description}
            </p>

            <Link
              to={`/replay?incidentId=${detail.incidentId}`}
              className="mt-6 inline-flex items-center gap-2
                         rounded-lg bg-cyan-500/10 px-4 py-3
                         text-sm text-cyan-400"
            >
              <History size={18} />
              Open Time-Travel Debugger
            </Link>

          </Panel>

          <Panel title="Anomaly Metadata">

            {Object.entries(detail.trigger.metadata).map(
              ([key, value]) => (
                <div
                  key={key}
                  className="flex justify-between gap-4
                             border-b border-slate-800 py-3"
                >
                  <span className="text-slate-400">
                    {key}
                  </span>

                  <span className="break-all font-mono">
                    {value}
                  </span>
                </div>
              )
            )}

          </Panel>

          <Panel title={`Captured Events (${detail.eventCount})`}>

            <div className="max-h-96 overflow-auto">
              <table className="w-full text-left text-sm">

                <thead className="sticky top-0 bg-[#111827]
                                  text-slate-500">
                  <tr>
                    <th className="py-3">Sequence</th>
                    <th>Recorded Time</th>
                    <th>Symbol</th>
                    <th>Price</th>
                    <th>Quantity</th>
                    <th>Delay</th>
                  </tr>
                </thead>

                <tbody>
                  {detail.events.map(record => (
                    <tr
                      key={record.sequence}
                      className="border-t border-slate-800"
                    >
                      <td className="py-3">
                        {record.sequence}
                      </td>

                      <td>
                        {new Date(record.recordedAt)
                          .toLocaleTimeString()}
                      </td>

                      <td>{record.event.symbol}</td>

                      <td>
                        ${Number(record.event.price).toFixed(2)}
                      </td>

                      <td>{record.event.quantity}</td>

                      <td>
                        {record.event.observedDelayMillis} ms
                      </td>
                    </tr>
                  ))}
                </tbody>

              </table>
            </div>

          </Panel>
        </>
      )}

    </div>
  )
}