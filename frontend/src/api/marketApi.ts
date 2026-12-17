import { getData, postData } from './client'

import type {
  AnalyticsResponse,
  SymbolResponse,
  TradeResponse,
  FeedHealthResponse,
  MetricsResponse,
  AnomalySummaryResponse,
  IncidentSummaryResponse,
  IncidentDetailResponse,
  ListResponse,
  ReplayRequest,
  ReplayResponse,
} from '../types/market'

const BASE = '/api/v1'

export const marketApi = {

  getSymbols: () =>
    getData<SymbolResponse[]>(`${BASE}/symbols`),

  getAllAnalytics: () =>
    getData<AnalyticsResponse[]>(`${BASE}/analytics`),

  getAnalytics: (symbol: string) =>
    getData<AnalyticsResponse>(
      `${BASE}/analytics/${encodeURIComponent(symbol)}`
    ),

  getTrades: (symbol: string, limit = 100) =>
    getData<ListResponse<TradeResponse>>(
      `${BASE}/trades/${encodeURIComponent(symbol)}`,
      { limit }
    ),

  getHealth: () =>
    getData<FeedHealthResponse[]>(`${BASE}/health`),

  getMetrics: () =>
    getData<MetricsResponse>(`${BASE}/metrics`),

  getAnomalySummary: () =>
    getData<AnomalySummaryResponse>(
      `${BASE}/anomalies/summary`
    ),

  getIncidents: (limit = 20, symbol?: string) =>
    getData<ListResponse<IncidentSummaryResponse>>(
      `${BASE}/incidents`,
      { limit, symbol }
    ),

  getIncident: (incidentId: string) =>
    getData<IncidentDetailResponse>(
      `${BASE}/incidents/${incidentId}`
    ),

  replayIncident: (
    incidentId: string,
    request: ReplayRequest
  ) =>
    postData<ReplayResponse, ReplayRequest>(
      `${BASE}/incidents/${incidentId}/replay`,
      request
    ),
}