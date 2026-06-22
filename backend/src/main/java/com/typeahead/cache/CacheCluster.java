package com.typeahead.cache;

import com.typeahead.dto.SuggestionDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Routes prefix keys to one of three cache nodes using consistent hashing.
 */
@Component
public class CacheCluster {

    private static final Logger log = LoggerFactory.getLogger(CacheCluster.class);

    private final ConsistentHashRing hashRing;
    private final Map<String, CacheNode> nodes = new HashMap<>();
    private final long ttlSeconds;

    public CacheCluster(@Value("${cache.ttl-minutes:5}") int ttlMinutes) {
        this.ttlSeconds = ttlMinutes * 60L;
        this.hashRing = new ConsistentHashRing("node-1", "node-2", "node-3");
        nodes.put("node-1", new CacheNode("node-1"));
        nodes.put("node-2", new CacheNode("node-2"));
        nodes.put("node-3", new CacheNode("node-3"));
        log.info("Cache cluster started with nodes: node-1, node-2, node-3 (TTL={}min)", ttlMinutes);
    }

    public String resolveNodeId(String prefix) {
        return hashRing.getNodeForKey(prefix.toLowerCase());
    }

    public List<SuggestionDto> get(String prefix) {
        String nodeId = resolveNodeId(prefix);
        CacheNode node = nodes.get(nodeId);
        return node.get(prefix.toLowerCase(), ttlSeconds);
    }

    public void put(String prefix, List<SuggestionDto> suggestions) {
        String nodeId = resolveNodeId(prefix);
        nodes.get(nodeId).put(prefix.toLowerCase(), suggestions, ttlSeconds);
        log.debug("Cached prefix '{}' on {}", prefix, nodeId);
    }

    public void invalidate(String prefix) {
        String nodeId = resolveNodeId(prefix);
        nodes.get(nodeId).invalidate(prefix.toLowerCase());
    }

    public boolean isCached(String prefix) {
        String nodeId = resolveNodeId(prefix);
        return nodes.get(nodeId).contains(prefix.toLowerCase(), ttlSeconds);
    }

    public ConsistentHashRing getHashRing() {
        return hashRing;
    }
}
