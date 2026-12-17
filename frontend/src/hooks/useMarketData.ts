import { useQuery, useMutation } from '@tanstack/react-query'
import { marketApi } from '../api/marketApi'
import type { ReplayRequest } from '../types/market'

export function useSymbols() {
  return useQuery({
    queryKey: ['symbols'],
    queryFn: marketApi.getSymbols,
    refetchInterval: 60000,
  })
}

export function useAnalytics() {
  return useQuery({
    queryKey: ['analytics'],
    queryFn: marketApi.getAllAnalytics,
    refetchInterval: 2000,
  })
}

export function useTrades(symbol: string) {
  return useQuery({
    queryKey: ['trades', symbol],
    queryFn: () => marketApi.getTrades(symbol),
    enabled: Boolean(symbol),
    refetchInterval: 3000,
  })
}

export function useMetrics() {
  return useQuery({
    queryKey: ['metrics'],
    queryFn: marketApi.getMetrics,
    refetchInterval: 2000,
  })
}

export function useFeedHealth() {
  return useQuery({
    queryKey: ['feed-health'],
    queryFn: marketApi.getHealth,
    refetchInterval: 5000,
  })
}

export function useAnomalies() {
  return useQuery({
    queryKey: ['anomalies'],
    queryFn: marketApi.getAnomalySummary,
    refetchInterval: 3000,
  })
}

export function useIncidents(symbol?: string) {
  return useQuery({
    queryKey: ['incidents', symbol],
    queryFn: () => marketApi.getIncidents(20, symbol),
    refetchInterval: 5000,
  })
}

export function useIncident(incidentId: string) {
  return useQuery({
    queryKey: ['incident', incidentId],
    queryFn: () => marketApi.getIncident(incidentId),
    enabled: Boolean(incidentId),
  })
}

export function useReplay() {
  return useMutation({
    mutationFn: ({
      incidentId,
      request,
    }: {
      incidentId: string
      request: ReplayRequest
    }) => marketApi.replayIncident(incidentId, request),
  })
}