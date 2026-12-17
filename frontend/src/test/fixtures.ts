import type {
  TradeResponse,
  AnalyticsResponse,
  MetricsResponse,
  AnomalyResponse,
  AnomalySummaryResponse,
  IncidentSummaryResponse,
  IncidentDetailResponse,
  ReplayResponse,
  FeedHealthResponse,
} from '../types/market'

export const timestamp = '2026-12-16T15:30:00Z'

export const symbols = [
  { symbol: 'AAPL' },
  { symbol: 'NVDA' },
  { symbol: 'MSFT' },
  { symbol: 'GS' },
  { symbol: 'JPM' },
]

export const trade: TradeResponse = {
  exchange: 'TEST',
  symbol: 'AAPL',
  tradeId: 'trade-1',
  price: 150,
  quantity: 10,
  notionalValue: 1500,
  eventTime: timestamp,
  receivedTime: timestamp,
  observedDelayMillis: 5,
}

export const analytics: AnalyticsResponse[] = [
  {
    symbol: 'AAPL',
    lastPrice: 150,
    tradeCount: 100,
    sma20: 149,
    sma50: 148,
    sma200: 145,
    vwap: 149.50,
    totalVolume: 10000,
    volatility: 0.0025,
    rollingHigh: 155,
    rollingLow: 145,
    rollingRange: 10,
    lastEventTime: timestamp,
    updatedAt: timestamp,
  },
  {
    symbol: 'NVDA',
    lastPrice: 180,
    tradeCount: 200,
    sma20: 179,
    sma50: 178,
    sma200: 175,
    vwap: 179.50,
    totalVolume: 20000,
    volatility: 0.0035,
    rollingHigh: 185,
    rollingLow: 175,
    rollingRange: 10,
    lastEventTime: timestamp,
    updatedAt: timestamp,
  },
]

export const health: FeedHealthResponse[] = [
  { symbol: 'AAPL', health: 'HEALTHY' },
  { symbol: 'NVDA', health: 'CRITICAL' },
  { symbol: 'MSFT', health: 'WARNING' },
]

export const metrics: MetricsResponse = {
  market: {
    received: 1000,
    published: 1000,
    processed: 995,
    rejected: 0,
    failed: 5,
    rejectionRate: 0,
  },
  persistence: {
    inserted: 990,
    duplicates: 5,
    unknown: 0,
    rejected: 0,
    failed: 0,
    batches: 10,
  },
}

export const anomalies: AnomalySummaryResponse = {
  totalAnomalies: 5,
  criticalAnomalies: 2,
  countsByType: {
    PRICE_SPIKE: 2,
    HIGH_LATENCY: 1,
    DUPLICATE_TRADE: 1,
    STALE_FEED: 0,
    OUT_OF_ORDER_EVENT: 1,
    FEED_DISCONNECTED: 0,
    CLOCK_SKEW: 0,
    QUEUE_OVERFLOW: 0,
  },
}

export const trigger: AnomalyResponse = {
  anomalyId: 'anomaly-1',
  type: 'PRICE_SPIKE',
  severity: 'CRITICAL',
  symbol: 'AAPL',
  detectedAt: timestamp,
  description: 'Unexpected price movement',
  metadata: {
    tradeId: 'trade-1',
    zScore: '8.5',
  },
}

export const incidentSummary: IncidentSummaryResponse = {
  incidentId: 'incident-1',
  symbol: 'AAPL',
  triggerType: 'PRICE_SPIKE',
  severity: 'CRITICAL',
  status: 'COMPLETED',
  captureStart: timestamp,
  captureEnd: timestamp,
  eventCount: 1,
}

export const incident: IncidentDetailResponse = {
  incidentId: 'incident-1',
  symbol: 'AAPL',
  status: 'COMPLETED',
  trigger,
  captureStart: timestamp,
  captureEnd: timestamp,
  eventCount: 1,
  events: [
    {
      sequence: 1,
      recordedAt: timestamp,
      event: trade,
    },
  ],
}

export const replay: ReplayResponse = {
  replayId: 'replay-1',
  incidentId: 'incident-1',
  symbol: 'AAPL',
  mode: 'INSTANT',
  status: 'COMPLETED',
  startedAt: timestamp,
  completedAt: timestamp,
  executionDurationMillis: 50,
  totalEvents: 1,
  processedEvents: 1,
  failedEvents: 0,
  successRate: 100,
  eventsPerSecond: 20,
  originalAnomalyReproduced: true,
  exactMatch: true,
  matchLevel: 'EXACT',
  differences: [],
  originalTrigger: trigger,
  detectedAnomalies: [
    {
      eventSequence: 1,
      originalRecordedAt: timestamp,
      anomaly: trigger,
    },
  ],
}