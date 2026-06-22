package com.typeahead.dto;

public record MetricsResponse(
        long totalRequests,
        long suggestRequests,
        long searchRequests,
        long cacheHits,
        long cacheMisses,
        long dbReads,
        long dbWrites,
        double averageLatencyMs,
        double p95LatencyMs
) {
}
