# Architecture — Search Typeahead System

## Overview

A typeahead service that suggests queries as the user types, records searches, surfaces trending terms, and caches hot prefix results behind a consistent hash ring.

```
┌─────────────┐     HTTP      ┌──────────────────────────────────────────┐
│  React UI   │──────────────▶│           Spring Boot API                │
│  (Vite)     │◀──────────────│  Controllers → Services → Repository   │
└─────────────┘               └───────┬──────────────────┬───────────────┘
                                      │                  │
                         ┌────────────▼────────┐   ┌─────▼─────┐
                         │  Cache Cluster      │   │ PostgreSQL │
                         │  (3 simulated nodes)│   │ search_    │
                         │  ConsistentHashRing │   │ queries    │
                         └─────────────────────┘   └────────────┘
                                      ▲
                         ┌────────────┴────────────┐
                         │  SearchBufferService    │
                         │  (in-memory batch)      │
                         └─────────────────────────┘
```

## Database

Table: `search_queries`

| Column           | Purpose                          |
|------------------|----------------------------------|
| id               | Primary key                      |
| query            | Unique search text (indexed)     |
| total_count      | All-time popularity              |
| recent_count     | Recency-weighted activity        |
| last_searched_at | Last time query was searched     |

**Reads:** `/suggest` runs a case-insensitive `LIKE 'prefix%'` query on cache miss.

**Writes:** Not on every search — batched via buffer (see below).

CSV seed data loads once at startup if the table is empty.

## Cache

Simulates a distributed cache without running Redis:

- **CacheNode** — local map of `prefix → List<SuggestionDto>` with TTL
- **CacheCluster** — routes keys to nodes via hash ring
- **ConsistentHashRing** — MD5 hash + 150 virtual nodes per physical node

Why consistent hashing? Adding/removing a node only moves keys near that node on the ring, unlike `hash(key) % N` which reshuffles everything.

```
prefix "iph" ──hash──▶ ring lookup ──▶ node-2 ──▶ [cached suggestions]
```

TTL: 5 minutes. `invalidate()` clears entries after new searches (short prefixes).

Debug endpoint `/cache/debug` exposes which node owns a prefix and whether a hit exists.

## Consistent Hashing

1. Each node gets multiple virtual positions on a sorted ring
2. Hash the cache key (lowercased prefix)
3. Walk clockwise to the first virtual node ≥ key hash
4. That virtual node maps to a physical node id (`node-1`, etc.)

This keeps ownership stable and spreads keys evenly.

## Trending Ranking

Two layers:

1. **Decay scheduler** (every 30 min): `recent_count *= 0.9`  
   Old spikes fade so trending reflects recent interest, not yesterday's news.

2. **Ranking mode** (`ranking.mode=trending`):  
   `score = 0.7 * norm(total_count) + 0.3 * norm(recent_count)`  
   Blends evergreen popularity with what's hot right now.

Basic mode ignores recent signal: `score = total_count`.

## Batch Writes

```
POST /search
    │
    ▼
SearchBufferService.recordSearch()
    │  ConcurrentHashMap<query, AtomicLong> += 1
    │
    ├── every 30s (@Scheduled)
    └── OR pending events >= 1000
            │
            ▼
        flush(): aggregate duplicates
            │
            ▼
        one UPDATE/INSERT per unique query
```

Example: 100 searches for "iphone" in one window → single DB write `total_count += 100`.

Logging on flush helps verify batching in demos (`Batch flush complete`).

## Request Flow — Suggest

```
GET /suggest?q=iph
  1. normalize prefix
  2. cacheCluster.get("iph")
     ├─ HIT  → return (log + metric)
     └─ MISS → DB prefix query
               rank top 10
               cacheCluster.put()
               return
```

## Metrics

`MetricsService` holds atomic counters and a rolling latency list for avg/p95. Not production-grade observability, but enough for the assignment's `/metrics` endpoint.

## Frontend

- **SearchBox** — debounced `/suggest`, keyboard nav, submit
- **SuggestionsDropdown** — click to fill input
- **TrendingPanel** — `/trending`, refreshes every 60s

Vite dev server proxies API to port 8080.

## What We Didn't Build (and why)

- Real Redis cluster — simulated in-process for assignment scope
- Kafka — documented as durability upgrade path
- Trie index — Postgres LIKE is fine for demo dataset size

These are natural next steps if the dataset or QPS grows.
