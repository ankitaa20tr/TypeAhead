package com.typeahead.cache;

import com.typeahead.dto.SuggestionDto;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * One simulated cache server. In a real cluster each node would be a separate JVM/process.
 */
public class CacheNode {

    private final String nodeId;
    private final Map<String, CacheEntry> store = new ConcurrentHashMap<>();

    public CacheNode(String nodeId) {
        this.nodeId = nodeId;
    }

    public String getNodeId() {
        return nodeId;
    }

    public List<SuggestionDto> get(String key, long ttlSeconds) {
        CacheEntry entry = store.get(key);
        if (entry == null) {
            return null;
        }
        if (Instant.now().isAfter(entry.expiresAt())) {
            store.remove(key);
            return null;
        }
        return entry.suggestions();
    }

    public void put(String key, List<SuggestionDto> suggestions, long ttlSeconds) {
        Instant expiresAt = Instant.now().plusSeconds(ttlSeconds);
        store.put(key, new CacheEntry(suggestions, expiresAt));
    }

    public void invalidate(String key) {
        store.remove(key);
    }

    public boolean contains(String key, long ttlSeconds) {
        return get(key, ttlSeconds) != null;
    }

    private record CacheEntry(List<SuggestionDto> suggestions, Instant expiresAt) {
    }
}
