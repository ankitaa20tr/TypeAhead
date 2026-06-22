# Search Typeahead System

HLD assignment — prefix suggestions, trending searches, simulated distributed cache, and batched writes.

## Prerequisites

- Java 21
- Maven 3.9+
- Node.js 18+
- PostgreSQL 14+

## Setup

### 1. Database

**Option A — Mac Homebrew PostgreSQL (most common on macOS)**

Homebrew Postgres uses your macOS username, not `postgres`:

```bash
createdb typeahead   # skip if already exists
cd backend
mvn spring-boot:run
```

Defaults: user = your OS username, empty password, database `typeahead`.

**Option B — Docker**

```bash
docker compose up -d
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=docker
```

**Option C — Custom credentials**

```bash
export DB_USER=postgres
export DB_PASSWORD=yourpassword
export DB_URL=jdbc:postgresql://localhost:5432/typeahead
mvn spring-boot:run
```

| Variable    | Default (Mac Homebrew)              |
|-------------|-------------------------------------|
| DB_URL      | jdbc:postgresql://localhost:5432/typeahead |
| DB_USER     | your OS username (`${user.name}`)   |
| DB_PASSWORD | empty                               |

### 2. Backend

```bash
cd backend
mvn spring-boot:run
```

Server starts on `http://localhost:8080`.

On first startup, `queries.csv` is bulk-loaded into `search_queries` only if the table is empty.

### 3. Frontend

```bash
cd frontend
npm install
npm run dev
```

UI at `http://localhost:5173` (proxies API calls to backend).

## API Documentation

### GET /suggest?q=&lt;prefix&gt;

Returns up to 10 prefix matches, ranked by score.

```json
[
  { "query": "iphone", "score": 100000.0 },
  { "query": "iphone 15", "score": 85000.0 }
]
```

Handles empty/missing `q` (returns `[]`), mixed case, and no matches.

### POST /search

```json
{ "query": "iphone" }
```

Response:

```json
{ "message": "Searched" }
```

Search counts are buffered in memory and flushed every 30s or at 1000 events.

### GET /trending

Top 10 queries by `recent_count` (recency-aware trending).

### GET /cache/debug?prefix=&lt;prefix&gt;

```json
{
  "cacheNode": "node-2",
  "cacheHit": true,
  "key": "iph"
}
```

### GET /metrics

```json
{
  "totalRequests": 120,
  "suggestRequests": 80,
  "searchRequests": 15,
  "cacheHits": 45,
  "cacheMisses": 35,
  "dbReads": 40,
  "dbWrites": 5,
  "averageLatencyMs": 12.5,
  "p95LatencyMs": 28.0
}
```

## Design Choices

### Ranking modes

Set in `application.properties`:

```properties
ranking.mode=basic
# or
ranking.mode=trending
```

- **basic** — score = `total_count` (pure popularity)
- **trending** — `0.7 * norm(total) + 0.3 * norm(recent)` for balanced suggestions

### Cache strategy

Three in-memory nodes (`node-1`, `node-2`, `node-3`) behind a consistent hash ring with virtual nodes. Prefix is the cache key; TTL is 5 minutes.

Flow: cache check → hit returns → miss queries DB → store → return.

### Trending strategy

Each search bumps `recent_count`. A scheduler every 30 minutes multiplies all `recent_count` values by 0.9 so older activity fades — approximates a rolling window without storing per-hour buckets.

### Batch write strategy

`SearchBufferService` uses `ConcurrentHashMap<String, AtomicLong>`. Searches increment in memory; flush aggregates duplicates and writes one update per query. Avoids DB write on every keystroke/submit.

## Tradeoffs

| Choice | Benefit | Cost |
|--------|---------|------|
| In-memory batch buffer | High write throughput | Possible data loss on crash |
| Simulated cache (not Redis) | Easy to demo consistent hashing | Not truly distributed |
| JPA prefix query | Simple to implement | May need trie/ES at huge scale |
| Decay multiplier vs time buckets | Simple scheduler | Less precise 24h window |

## What happens if the app crashes before flush?

Buffered searches live only in the JVM heap. If the process dies before the 30s flush (or 1000-event threshold), those increments are **lost**. `total_count` and `recent_count` stay at last persisted values.

This is the classic **performance vs durability** tradeoff: batching reduces DB load but widens the durability window.

**Future improvement:** publish each search to **Kafka** (or another durable log). A consumer batch-writes to Postgres. Crash recovery replays the log; no in-memory-only state.

## Performance Metrics

Tracked in `MetricsService` and exposed at `/metrics`:

- Request counts (total, suggest, search)
- Cache hits / misses
- DB reads / writes
- Average and p95 latency (last 500 samples)

Watch cache hit ratio after warming prefixes — repeated `/suggest?q=iph` should show hits in logs and metrics.

## Running Tests

```bash
cd backend
mvn test
```

Tests cover: `ConsistentHashRing`, `SuggestionService`, `SearchBufferService` (batch writer), `TrendingRankingStrategy`.

## Troubleshooting

### `BUILD FAILURE` when running `mvn spring-boot:run`

This is usually a **startup failure**, not a compile error. Run `mvn clean compile` first — if that succeeds, the problem is runtime config.

**`FATAL: role "postgres" does not exist`** (Mac Homebrew Postgres)

Homebrew creates a Postgres superuser matching your macOS username, not `postgres`. The default config now uses `${user.name}` automatically. Just run:

```bash
createdb typeahead
mvn spring-boot:run
```

If you use Docker Postgres instead, run with the `docker` profile:

```bash
docker compose up -d
mvn spring-boot:run -Dspring-boot.run.profiles=docker
```

**`Connection refused` on port 5432**

PostgreSQL is not running. Start it:

```bash
brew services start postgresql@14   # or your installed version
```

**Port 8080 already in use**

Stop the other process or set `server.port=8081` in `application.properties`.

## Project Layout

```
backend/          Spring Boot API
frontend/         React + Vite UI
docs/             Architecture notes
```

See [docs/architecture.md](docs/architecture.md) for system diagram and component breakdown.
