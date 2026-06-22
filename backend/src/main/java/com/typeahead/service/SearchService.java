package com.typeahead.service;

import com.typeahead.cache.CacheCluster;
import org.springframework.stereotype.Service;

@Service
public class SearchService {

    private final SearchBufferService bufferService;
    private final CacheCluster cacheCluster;

    public SearchService(SearchBufferService bufferService, CacheCluster cacheCluster) {
        this.bufferService = bufferService;
        this.cacheCluster = cacheCluster;
    }

    public void recordSearch(String query) {
        if (query == null || query.trim().isEmpty()) {
            return;
        }

        String normalized = query.trim();
        bufferService.recordSearch(normalized);

        // invalidate cached prefixes that could include this query
        // simple approach: invalidate first 3 chars prefix cache (assignment scope)
        if (normalized.length() >= 1) {
            for (int len = 1; len <= Math.min(3, normalized.length()); len++) {
                cacheCluster.invalidate(normalized.substring(0, len).toLowerCase());
            }
        }
    }
}
