# MarketPulse-Sentinel

Real-Time Financial Market Surveillance and Historical Incident Replay Platform

MarketPulse-Sentinel is a full-stack financial engineering platform built with Java, Spring Boot, PostgreSQL, and React. It consumes live equity market data through Alpaca WebSockets, processes trades concurrently, detects abnormal market behavior, and enables engineers to investigate and replay historical market incidents.

## Key Features

- Live equity market data ingestion using Alpaca IEX WebSockets.
- Concurrent trade processing using partitioned, bounded event queues.
- Symbol-based partitioning and independent consumer threads.
- Real-time financial analytics and rolling statistical calculations.
- Market anomaly detection and feed health monitoring.
- Asynchronous batch persistence using PostgreSQL.
- Historical incident capture and market event replay.
- Interactive financial dashboard with seven dedicated workspaces.
- Containerized deployment using Docker Compose.

## System Architecture

```mermaid
flowchart TD
    A[Alpaca Market Data WebSocket] --> B[WebSocket Client]
    B --> C[Trade Parser]
    C --> D[Partitioned Event Queue]

    D --> E1[Partition 0 Consumer]
    D --> E2[Partition 1 Consumer]
    D --> E3[Partition 2 Consumer]

    E1 --> F[Financial Analytics]
    E2 --> F
    E3 --> F

    E1 --> G[Anomaly Detection]
    E2 --> G
    E3 --> G

    E1 --> H[Trade Persistence Queue]
    E2 --> H
    E3 --> H

    H --> I[Batch Database Writer]
    I --> J[(PostgreSQL)]

    G --> K[Incident Recorder]
    K --> L[Incident Persistence]
    L --> J

    J --> M[Historical Replay Engine]
    M --> N[Anomaly Comparator]

    F --> O[Spring Boot REST API]
    J --> O
    G --> O
    N --> O

    O --> P[Nginx Reverse Proxy]
    P --> Q[React Dashboard]
```

## Financial Analytics

| Indicator | Description |
|---|---|
| SMA 20 | Moving average over 20 price observations |
| SMA 50 | Moving average over 50 price observations |
| SMA 200 | Moving average over 200 price observations |
| VWAP | Volume-weighted average price |
| Rolling Volatility | Statistical price movement measurement |
| Rolling High | Maximum price within a rolling window |
| Rolling Low | Minimum price within a rolling window |
| Rolling Range | Difference between rolling high and low |
| OHLC | Open, high, low, and close price aggregation |
| Trade Volume | Aggregate traded quantity |

## Market Anomaly Detection

The anomaly model supports the following categories:

| Anomaly | Description |
|---|---|
| PRICE_SPIKE | Statistically unusual price movement |
| HIGH_LATENCY | Excessive observed market event delay |
| DUPLICATE_TRADE | Repeated trade identifier |
| OUT_OF_ORDER_EVENT | Trade arriving outside the permitted ordering window |
| CLOCK_SKEW | Unexpected event timestamp difference |
| STALE_FEED | Missing market updates during regular trading hours |
| FEED_DISCONNECTED | Market feed connectivity failure |
| QUEUE_OVERFLOW | Event processing capacity exceeded |

Feed health monitoring uses four states:

- HEALTHY
- DEGRADED
- CRITICAL
- RECOVERING

Connection health and anomaly detection are separate from financial price calculations.

## Market Time-Travel Debugger

The platform provides historical incident investigation and replay capabilities.

When supported anomalies are detected, the incident recording pipeline captures surrounding market events for subsequent investigation.

### Incident Replay Workflow

```mermaid
flowchart LR
    A[Market Anomaly] --> B[Incident Recorder]
    B --> C[Pre and Post Event Capture]
    C --> D[(PostgreSQL)]
    D --> E[Replay Engine]
    E --> F[Anomaly Detection]
    F --> G[Anomaly Comparator]
    G --> H[Replay Verification]
```

Supported replay modes:

- INSTANT: Processes captured events without intentional timing delays.
- REAL_TIME: Preserves original event timing intervals.
- ACCELERATED: Replays events using a configurable speed multiplier.

Replay results include:

- Processed and failed event counts.
- Execution duration.
- Replay throughput.
- Original anomaly reproduction status.
- Exact-match verification.
- Detected anomalies and comparison differences.

Replay reproduces captured observations for debugging purposes. It does not execute financial trades.

## Performance Benchmark

An isolated queue-and-analytics benchmark produced the following results:

| Metric | Observed Result |
|---|---:|
| Processing throughput | 49,989.60 events/sec |
| P99 processing latency | 0.059 ms |
| Configured benchmark load | 50,000 events/sec |
| Reported queue rejections | 0 |

These measurements represent an isolated processing benchmark, not full end-to-end WebSocket, database, or frontend performance.

## Engineering Concepts

### Core Java

- Records and immutable event models.
- Java Collections Framework.
- BigDecimal financial calculations.
- ExecutorService and ScheduledExecutorService.
- ConcurrentHashMap.
- Thread-safe event processing.
- Java HTTP and WebSocket clients.

### Concurrent Systems

- Symbol-based event partitioning.
- Independent partition consumers.
- Bounded queues and overflow handling.
- Asynchronous database persistence.
- Producer-consumer architecture.
- Graceful application lifecycle management.

### Algorithms and Data Structures

- Hash-based symbol partitioning.
- Sliding-window calculations.
- Moving averages.
- Rolling statistical calculations.
- Time-bucket OHLC aggregation.
- Trade deduplication.
- Historical event sequencing.

### Database Engineering

- PostgreSQL relational persistence.
- JDBC-based database operations.
- Batch inserts.
- Composite indexes.
- Unique trade constraints.
- Incident and historical event storage.

## Frontend Workspaces

The React dashboard contains seven workspaces:

1. Overview
2. Market Analytics
3. Feed Health
4. Anomaly Monitoring
5. Incident Investigation
6. Market Time-Travel Debugger
7. System Metrics

The frontend uses TanStack Query for periodic API polling, Lightweight Charts for financial candlestick charts, and Recharts for operational metrics.

## Technology Stack

| Layer | Technologies |
|---|---|
| Backend | Java 21, Spring Boot, Maven |
| Market Data | Alpaca IEX WebSocket API |
| Database | PostgreSQL 17 |
| Frontend | React, TypeScript, Vite |
| State and API Integration | TanStack Query, Axios |
| Financial Charts | Lightweight Charts, Recharts |
| Styling | Tailwind CSS |
| Testing | JUnit, Vitest, React Testing Library |
| Deployment | Docker, Docker Compose, Nginx |
| Monitoring | Spring Boot Actuator, Application Metrics |

## REST API

Base path: `/api/v1`

| Method | Endpoint | Description |
|---|---|---|
| GET | /symbols | Configured stock symbols |
| GET | /analytics | All market analytics |
| GET | /analytics/{symbol} | Symbol-specific analytics |
| GET | /trades/{symbol} | Recent recorded trades |
| GET | /health | Feed health |
| GET | /health/{symbol} | Symbol feed health |
| GET | /metrics | Processing and persistence metrics |
| GET | /anomalies/summary | Anomaly statistics |
| GET | /incidents | Recorded incidents |
| GET | /incidents/{incidentId} | Incident details |
| POST | /incidents/{incidentId}/replay | Execute historical replay |

## Getting Started

### Prerequisites

- Docker and Docker Compose
- Alpaca account and valid API credentials

For local development:

- Java 21
- Maven
- Node.js compatible with the frontend dependencies

### Clone the Repository

```bash
git clone https://github.com/anchalthool/marketpulse-sentinel.git
cd marketpulse-sentinel
```

### Configure Environment Variables

```bash
cp .env.example .env
```

Set the following variables in `.env`:

```dotenv
DB_USER=marketpulse
DB_PASSWORD=your_database_password
ALPACA_API_KEY=your_api_key
ALPACA_API_SECRET=your_api_secret
```

Never commit actual API credentials.

Ensure live ingestion is enabled:

```properties
marketpulse.runtime.enabled=true
```

### Start the Application

```bash
docker compose up -d --build
```

### Application URLs

| Service | URL |
|---|---|
| Financial Dashboard | http://localhost:3000 |
| Spring Boot API | http://localhost:8081/api/v1 |
| Application Health | http://localhost:8081/actuator/health |
| PostgreSQL | localhost:5433 |

### Monitor Application Logs

```bash
docker compose logs -f app
```

### Stop the Application

```bash
docker compose down
```

The PostgreSQL volume is retained when stopping the application.

## Market Data

The deployed application consumes real Alpaca IEX market data.

Default monitored symbols:

- AAPL
- NVDA
- MSFT
- GS
- JPM

Live trade availability depends on market activity and the configured Alpaca data feed.

Outside active trading periods, the application may display previously recorded trades or empty analytics.

Synthetic fixtures are restricted to testing and performance benchmarking.

## Testing

### Backend

```bash
mvn clean test
```

The backend previously passed 631 automated tests covering financial calculations, concurrency, persistence, anomaly detection, replay, and REST functionality.

### Frontend

```bash
cd frontend
npm ci
npm test
npm run test:coverage
npm run build
```

Frontend tests cover:

- Financial candlestick calculations.
- HTTP client behavior.
- API endpoint integration.
- React Query hooks.
- Dashboard navigation.
- Component rendering.
- Incident investigation.
- Replay configuration and result rendering.

## Docker Deployment

The application runs as three containers:

- marketpulse-app
- marketpulse-db
- marketpulse-frontend

All services communicate through a shared Docker bridge network.

The backend is configured with:

- 2 CPU allocation.
- 1 GB memory limit.
- 256 PID limit.
- JVM container-aware heap configuration.

PostgreSQL data is persisted through a named Docker volume.

## Known Limitations

- Market data is limited to the configured Alpaca feed.
- Benchmark results do not represent end-to-end production performance.
- Market session logic uses regular weekday trading hours and does not account for exchange holidays or early closures.
- Automatic reconnection and comprehensive connection-state handling require further development.
- Frontend candlesticks aggregate the recent trades returned by the backend rather than complete exchange historical candles.
- The platform is intended for local engineering demonstrations and is not a production trading execution system.

## Author

Anchal Thool

- GitHub: https://github.com/anchalthool
- Portfolio: https://anchalthool.github.io/

## Disclaimer

This project is intended for software engineering, financial data analysis, and distributed systems learning. It does not provide financial advice or execute trades.
