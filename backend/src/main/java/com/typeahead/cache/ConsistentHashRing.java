package com.typeahead.cache;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Consistent hash ring with virtual nodes so adding/removing a cache node
 * only reshuffles a fraction of keys (unlike plain modulo hashing).
 */
public class ConsistentHashRing {

    private static final int VIRTUAL_NODES_PER_PHYSICAL = 150;

    private final SortedMap<Long, String> ring = new TreeMap<>();

    public ConsistentHashRing(String... nodeIds) {
        for (String nodeId : nodeIds) {
            addNode(nodeId);
        }
    }

    public void addNode(String nodeId) {
        for (int i = 0; i < VIRTUAL_NODES_PER_PHYSICAL; i++) {
            long hash = hash(nodeId + "#" + i);
            ring.put(hash, nodeId);
        }
    }

    public String getNodeForKey(String key) {
        if (ring.isEmpty()) {
            throw new IllegalStateException("Hash ring has no nodes");
        }
        if (key == null || key.isEmpty()) {
            return ring.firstEntry().getValue();
        }

        long keyHash = hash(key);
        SortedMap<Long, String> tail = ring.tailMap(keyHash);
        Map.Entry<Long, String> entry = tail.isEmpty() ? ring.firstEntry() : tail.firstEntry();
        return entry.getValue();
    }

    public int size() {
        return ring.size();
    }

    static long hash(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            long value = 0;
            for (int i = 0; i < 8; i++) {
                value = (value << 8) | (digest[i] & 0xffL);
            }
            return value;
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("MD5 not available", e);
        }
    }
}
