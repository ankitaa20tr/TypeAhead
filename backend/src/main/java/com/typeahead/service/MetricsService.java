package com.typeahead.service;

import com.typeahead.dto.MetricsResponse;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * In-memory counters for assignment demo. Production would use Micrometer/Prometheus.
 */
@Service
public class MetricsService {

    private final AtomicLong totalRequests = new AtomicLong();
    private final AtomicLong suggestRequests = new AtomicLong();
    private final AtomicLong searchRequests = new AtomicLong();
    private final AtomicLong cacheHits = new AtomicLong();
    private final AtomicLong cacheMisses = new AtomicLong();
    private final AtomicLong dbReads = new AtomicLong();
    private final AtomicLong dbWrites = new AtomicLong();

    // keep last 500 latencies for rough p95
    private final List<Long> latencies = Collections.synchronizedList(new ArrayList<>());
    private static final int MAX_LATENCY_SAMPLES = 500;

    public void recordRequest() {
        totalRequests.incrementAndGet();
    }

    public void recordSuggest() {
        suggestRequests.incrementAndGet();
    }

    public void recordSearch() {
        searchRequests.incrementAndGet();
    }

    public void recordCacheHit() {
        cacheHits.incrementAndGet();
    }

    public void recordCacheMiss() {
        cacheMisses.incrementAndGet();
    }

    public void recordDbRead() {
        dbReads.incrementAndGet();
    }

    public void recordDbWrite(long count) {
        dbWrites.addAndGet(count);
    }

    public void recordLatency(long millis) {
        synchronized (latencies) {
            latencies.add(millis);
            if (latencies.size() > MAX_LATENCY_SAMPLES) {
                latencies.removeFirst();
            }
        }
    }

    public MetricsResponse snapshot() {
        List<Long> copy;
        synchronized (latencies) {
            copy = new ArrayList<>(latencies);
        }

        double avg = copy.isEmpty() ? 0 : copy.stream().mapToLong(Long::longValue).average().orElse(0);
        double p95 = computeP95(copy);

        return new MetricsResponse(
                totalRequests.get(),
                suggestRequests.get(),
                searchRequests.get(),
                cacheHits.get(),
                cacheMisses.get(),
                dbReads.get(),
                dbWrites.get(),
                round(avg),
                round(p95)
        );
    }

    private static double computeP95(List<Long> values) {
        if (values.isEmpty()) {
            return 0;
        }
        List<Long> sorted = new ArrayList<>(values);
        sorted.sort(Long::compareTo);
        int idx = (int) Math.ceil(0.95 * sorted.size()) - 1;
        idx = Math.max(0, Math.min(idx, sorted.size() - 1));
        return sorted.get(idx);
    }

    private static double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
