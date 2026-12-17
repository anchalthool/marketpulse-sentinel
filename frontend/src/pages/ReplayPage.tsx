import { useState } from 'react'
import { useSearchParams } from 'react-router-dom'

import {
  Play,
  Clock,
  Zap,
  CheckCircle2,
  AlertTriangle,
  Layers,
} from 'lucide-react'

import {
  useIncidents,
  useIncident,
  useReplay,
} from '../hooks/useMarketData'

import Panel from '../components/Panel'
import MetricCard from '../components/MetricCard'

type ReplayMode = 'INSTANT' | 'REAL_TIME' | 'ACCELERATED'

export default function ReplayPage() {

  const [params] = useSearchParams()

  const [incidentId, setIncidentId] = useState(
    params.get('incidentId') ?? ''
  )

  const [mode, setMode] = useState<ReplayMode>('INSTANT')
  const [speed, setSpeed] = useState(1)

  const incidents = useIncidents()
  const incident = useIncident(incidentId)
  const replay = useReplay()

  const result = replay.data

  const invalidSpeed =
    mode === 'ACCELERATED' &&
    (
      !Number.isFinite(speed) ||
      speed <= 0 ||
      speed > 100
    )

  function executeReplay() {

    if (!incidentId || invalidSpeed || replay.isPending) {
      return
    }

    replay.mutate({
      incidentId,
      request: {
        mode,
        speedMultiplier: mode === 'ACCELERATED' ? speed : 1,
      },
    })
  }

  return (
    <div className="space-y-6">

      <div>
        <h1 className="text-2xl font-bold text-white">
          Market Time-Travel Debugger
        </h1>

        <p className="mt-1 text-sm text-slate-400">
          Reproduce and investigate historical market anomalies
        </p>
      </div>

      <Panel title="Replay Configuration">

        <div className="grid gap-5 md:grid-cols-3">

          <div>
            <label className="mb-2 block text-sm text-slate-400">
              Select Incident
            </label>

            <select
              value={incidentId}
              disabled={replay.isPending}
              onChange={e => {
                setIncidentId(e.target.value)
                replay.reset()
              }}
              className="w-full rounded-lg border
                         border-slate-700 bg-slate-800 p-3"
            >
              <option value="">Select an incident</option>

              {incidentId &&
                !incidents.data?.items.some(
                  item => item.incidentId === incidentId
                ) && (
                  <option value={incidentId}>
                    {incidentId}
                  </option>
              )}

              {incidents.data?.items.map(item => (
                <option
                  key={item.incidentId}
                  value={item.incidentId}
                >
                  {item.symbol} — {item.triggerType}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="mb-2 block text-sm text-slate-400">
              Replay Mode
            </label>

            <select
              value={mode}
              disabled={replay.isPending}
              onChange={e =>
                setMode(e.target.value as ReplayMode)
              }
              className="w-full rounded-lg border
                         border-slate-700 bg-slate-800 p-3"
            >
              <option value="INSTANT">
                Instant
              </option>

              <option value="REAL_TIME">
                Real Time
              </option>

              <option value="ACCELERATED">
                Accelerated
              </option>
            </select>
          </div>

          <div>
            <label className="mb-2 block text-sm text-slate-400">
              Speed Multiplier
            </label>

            <input
              type="number"
              min={0.1}
              max={100}
              step={0.1}
              value={mode === 'ACCELERATED' ? speed : 1}
              disabled={
                replay.isPending || mode !== 'ACCELERATED'
              }
              onChange={e => setSpeed(Number(e.target.value))}
              className="w-full rounded-lg border
                         border-slate-700 bg-slate-800 p-3
                         disabled:cursor-not-allowed
                         disabled:opacity-50"
            />
          </div>

        </div>

        <div className="mt-5 rounded-lg border
                        border-slate-800 bg-slate-800/40
                        p-4 text-sm text-slate-400">

          {mode === 'INSTANT' && (
            <p>
              Process captured events without intentional
              timing delays.
            </p>
          )}

          {mode === 'REAL_TIME' && (
            <p>
              Replay captured events using their original
              timing intervals.
            </p>
          )}

          {mode === 'ACCELERATED' && (
            <p>
              Replay captured events at {speed}x
              their original speed.
            </p>
          )}

        </div>

        {invalidSpeed && (
          <p className="mt-3 text-sm text-red-400">
            Speed multiplier must be positive and cannot
            exceed 100.
          </p>
        )}

        <button
          onClick={executeReplay}
          disabled={
            !incidentId ||
            invalidSpeed ||
            replay.isPending
          }
          className="mt-6 flex items-center gap-2
                     rounded-lg bg-cyan-600 px-5 py-3
                     font-medium text-white
                     hover:bg-cyan-500
                     disabled:cursor-not-allowed
                     disabled:opacity-40"
        >
          <Play size={18} />

          {replay.isPending
            ? 'Executing Replay...'
            : 'Execute Historical Replay'}
        </button>

        {replay.isError && (
          <p className="mt-4 text-sm text-red-400">
            Replay failed: {replay.error.message}
          </p>
        )}

        {incidents.isError && (
          <p className="mt-4 text-red-400">
            Unable to retrieve incidents.
          </p>
        )}

        {incidents.data?.items.length === 0 && (
          <p className="mt-4 text-sm text-slate-500">
            No recorded incidents are currently available.
          </p>
        )}

      </Panel>

      {incidentId && incident.isLoading && (
        <p className="text-sm text-slate-400">
          Loading incident details...
        </p>
      )}

      {incident.isError && (
        <p className="text-sm text-red-400">
          Unable to retrieve incident details.
        </p>
      )}

      {incident.data && (
        <Panel title="Selected Incident">

          <div className="grid gap-4 md:grid-cols-3">

            <div>
              <p className="text-sm text-slate-500">
                Symbol
              </p>

              <p className="mt-2">
                {incident.data.symbol}
              </p>
            </div>

            <div>
              <p className="text-sm text-slate-500">
                Original Trigger
              </p>

              <p className="mt-2 text-amber-400">
                {incident.data.trigger.type}
              </p>
            </div>

            <div>
              <p className="text-sm text-slate-500">
                Captured Events
              </p>

              <p className="mt-2">
                {incident.data.eventCount}
              </p>
            </div>

          </div>

        </Panel>
      )}

      {result && (
        <>
          <Panel title="Replay Verification">

            <div className="flex items-center gap-3">

              {result.originalAnomalyReproduced
                ? <CheckCircle2 className="text-emerald-400" />
                : <AlertTriangle className="text-amber-400" />}

              <div>
                <h3 className="font-semibold">
                  {result.originalAnomalyReproduced
                    ? 'Original anomaly reproduced'
                    : 'Original anomaly not reproduced'}
                </h3>

                <p className="mt-1 text-sm text-slate-400">
                  Match level: {result.matchLevel}
                  {' | '}
                  Exact match: {result.exactMatch ? 'Yes' : 'No'}
                </p>
              </div>

            </div>

            <div className="mt-5 grid gap-4 md:grid-cols-3">

              <div>
                <p className="text-xs text-slate-500">
                  Replay Status
                </p>

                <p className="mt-1">
                  {result.status}
                </p>
              </div>

              <div>
                <p className="text-xs text-slate-500">
                  Replay Mode
                </p>

                <p className="mt-1">
                  {result.mode}
                </p>
              </div>

              <div>
                <p className="text-xs text-slate-500">
                  Total Events
                </p>

                <p className="mt-1">
                  {result.totalEvents}
                </p>
              </div>

            </div>

          </Panel>

          <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-4">

            <MetricCard
              title="Processed Events"
              value={result.processedEvents}
              icon={Layers}
            />

            <MetricCard
              title="Execution Time"
              value={`${result.executionDurationMillis} ms`}
              icon={Clock}
            />

            <MetricCard
              title="Events/sec"
              value={result.eventsPerSecond.toFixed(2)}
              icon={Zap}
              color="text-emerald-400"
            />

            <MetricCard
              title="Failed Events"
              value={result.failedEvents}
              icon={AlertTriangle}
              color="text-red-400"
            />

          </div>

          <div className="grid gap-6 xl:grid-cols-2">

            <Panel title="Original Anomaly">

              <p className="font-semibold text-amber-400">
                {result.originalTrigger.type}
              </p>

              <p className="mt-3 text-sm">
                {result.originalTrigger.description}
              </p>

              <p className="mt-3 text-sm text-slate-400">
                Severity: {result.originalTrigger.severity}
              </p>

              <div className="mt-5">

                {Object.entries(
                  result.originalTrigger.metadata
                ).map(([key, value]) => (

                  <div
                    key={key}
                    className="flex justify-between gap-4
                               border-b border-slate-800
                               py-3 text-sm"
                  >
                    <span className="text-slate-400">
                      {key}
                    </span>

                    <span className="break-all font-mono">
                      {value}
                    </span>
                  </div>

                ))}

              </div>

            </Panel>

            <Panel title="Detected During Replay">

              {result.detectedAnomalies.length === 0 && (
                <p className="text-slate-500">
                  No anomalies detected during replay.
                </p>
              )}

              {result.detectedAnomalies.map((item, index) => (
                <div
                  key={`${item.anomaly.anomalyId}-${index}`}
                  className="border-b border-slate-800 py-3"
                >
                  <p className="text-amber-400">
                    {item.anomaly.type}
                  </p>

                  <p className="mt-1 text-xs text-slate-400">
                    Event sequence: {item.eventSequence}
                    {' | '}
                    Severity: {item.anomaly.severity}
                  </p>

                  <p className="mt-2 text-sm text-slate-300">
                    {item.anomaly.description}
                  </p>

                  <p className="mt-2 text-xs text-slate-500">
                    Original recorded time:
                    {' '}
                    {new Date(
                      item.originalRecordedAt
                    ).toLocaleString()}
                  </p>
                </div>
              ))}

            </Panel>

          </div>

          <Panel title="Replay Differences">

            {result.differences.length === 0
              ? <p className="text-slate-400">
                  No differences reported by the comparator.
                </p>
              : result.differences.map((difference, index) => (
                  <p
                    key={index}
                    className="border-b border-slate-800
                               py-3 text-amber-400"
                  >
                    {difference}
                  </p>
                ))
            }

          </Panel>
        </>
      )}

    </div>
  )
}