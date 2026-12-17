export interface ApiResponse<T> {
  success: boolean
  timestamp: string
  data: T
}

export interface ListResponse<T> {
  items: T[]
  count: number
  limit: number
}

export interface SymbolResponse {
  symbol: string
}

export interface AnalyticsResponse {
  symbol: string
  lastPrice: number
  tradeCount: number

  sma20: number | null
  sma50: number | null
  sma200: number | null

  vwap: number | null
  totalVolume: number
  volatility: number | null

  rollingHigh: number | null
  rollingLow: number | null
  rollingRange: number | null

  lastEventTime: string
  updatedAt: string
}

export interface TradeResponse {
  exchange: string
  symbol: string
  tradeId: string

  price: number
  quantity: number
  notionalValue: number

  eventTime: string
  receivedTime: string
  observedDelayMillis: number
}

export interface FeedHealthResponse {
  symbol: string
  health: string
}

export interface MarketMetricsResponse {
  received: number
  published: number
  processed: number
  rejected: number
  failed: number
  rejectionRate: number
}

export interface PersistenceMetricsResponse {
  inserted: number
  duplicates: number
  unknown: number
  rejected: number
  failed: number
  batches: number
}

export interface MetricsResponse {
  market: MarketMetricsResponse
  persistence: PersistenceMetricsResponse
}

export interface AnomalyResponse {
  anomalyId: string
  type: string
  severity: string
  symbol: string
  detectedAt: string
  description: string
  metadata: Record<string, string>
}

export interface AnomalySummaryResponse {
  totalAnomalies: number
  criticalAnomalies: number
  countsByType: Record<string, number>
}

export interface IncidentSummaryResponse {
  incidentId: string
  symbol: string
  triggerType: string
  severity: string
  status: string
  captureStart: string
  captureEnd: string
  eventCount: number
}

export interface RecordedEventResponse {
  sequence: number
  recordedAt: string
  event: TradeResponse
}

export interface IncidentDetailResponse {
  incidentId: string
  symbol: string
  status: string
  trigger: AnomalyResponse
  captureStart: string
  captureEnd: string
  eventCount: number
  events: RecordedEventResponse[]
}

export interface ReplayRequest {
  mode: string
  speedMultiplier?: number
}

export interface ReplayedAnomalyResponse {
  eventSequence: number
  originalRecordedAt: string
  anomaly: AnomalyResponse
}

export interface ReplayResponse {
  replayId: string
  incidentId: string
  symbol: string
  mode: string
  status: string

  startedAt: string
  completedAt: string
  executionDurationMillis: number

  totalEvents: number
  processedEvents: number
  failedEvents: number

  successRate: number
  eventsPerSecond: number

  originalAnomalyReproduced: boolean
  exactMatch: boolean
  matchLevel: string

  differences: string[]
  originalTrigger: AnomalyResponse
  detectedAnomalies: ReplayedAnomalyResponse[]
}