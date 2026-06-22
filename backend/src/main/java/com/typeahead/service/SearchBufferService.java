package com.typeahead.service;

import com.typeahead.repository.SearchQueryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Batches search events in memory instead of hitting DB on every POST /search.
 * Tradeoff: faster writes but counts may be lost if the JVM dies before flush.
 */
@Service
public class SearchBufferService {

    private static final Logger log = LoggerFactory.getLogger(SearchBufferService.class);

    private final SearchQueryRepository repository;
    private final MetricsService metricsService;
    private final int maxEvents;

    private final ConcurrentHashMap<String, AtomicLong> buffer = new ConcurrentHashMap<>();
    private final AtomicInteger pendingEvents = new AtomicInteger(0);

    public SearchBufferService(
            SearchQueryRepository repository,
            MetricsService metricsService,
            @Value("${search.buffer.max-events:1000}") int maxEvents) {
        this.repository = repository;
        this.metricsService = metricsService;
        this.maxEvents = maxEvents;
    }

    public void recordSearch(String query) {
        String key = query.trim().toLowerCase();
        buffer.computeIfAbsent(key, k -> new AtomicLong()).incrementAndGet();
        int count = pendingEvents.incrementAndGet();
        log.debug("Buffered search for '{}', pending events={}", key, count);

        if (count >= maxEvents) {
            log.info("Buffer reached {} events, triggering flush", maxEvents);
            flush();
        }
    }

    @Scheduled(fixedDelayString = "${search.buffer.flush-interval-ms:30000}")
    public void scheduledFlush() {
        if (pendingEvents.get() > 0) {
            flush();
        }
    }

    @Transactional
    public synchronized void flush() {
        if (buffer.isEmpty()) {
            return;
        }

        Map<String, Long> snapshot = drainBuffer();
        log.info("Flushing {} unique queries from search buffer", snapshot.size());

        long writeOps = 0;
        for (Map.Entry<String, Long> entry : snapshot.entrySet()) {
            String queryText = entry.getKey();
            long increment = entry.getValue();

            var existing = repository.findByQueryIgnoreCase(queryText);
            if (existing.isPresent()) {
                var sq = existing.get();
                sq.setTotalCount(sq.getTotalCount() + increment);
                sq.setRecentCount(sq.getRecentCount() + increment);
                sq.setLastSearchedAt(Instant.now());
                repository.save(sq);
            } else {
                var sq = new com.typeahead.entity.SearchQuery();
                sq.setQuery(queryText);
                sq.setTotalCount(increment);
                sq.setRecentCount(increment);
                sq.setLastSearchedAt(Instant.now());
                repository.save(sq);
            }
            writeOps++;
        }

        metricsService.recordDbWrite(writeOps);
        log.info("Batch flush complete, {} DB upserts", writeOps);
    }

    private Map<String, Long> drainBuffer() {
        Map<String, Long> snapshot = new HashMap<>();
        for (Map.Entry<String, AtomicLong> entry : buffer.entrySet()) {
            long val = entry.getValue().getAndSet(0);
            if (val > 0) {
                snapshot.put(entry.getKey(), val);
            }
        }
        buffer.entrySet().removeIf(e -> e.getValue().get() == 0);
        pendingEvents.set(0);
        return snapshot;
    }

    public int pendingEventCount() {
        return pendingEvents.get();
    }
}
