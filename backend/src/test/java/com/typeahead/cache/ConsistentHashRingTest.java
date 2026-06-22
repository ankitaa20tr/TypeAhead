package com.typeahead.cache;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ConsistentHashRingTest {

    @Test
    void sameKeyAlwaysMapsToSameNode() {
        ConsistentHashRing ring = new ConsistentHashRing("node-1", "node-2", "node-3");
        String first = ring.getNodeForKey("iph");
        assertTrue(first.startsWith("node-"));
        assertEquals(first, ring.getNodeForKey("iph"));
    }

    @Test
    void keysDistributeAcrossNodes() {
        ConsistentHashRing ring = new ConsistentHashRing("node-1", "node-2", "node-3");
        Set<String> nodes = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            nodes.add(ring.getNodeForKey("prefix-" + i));
        }
        assertTrue(nodes.size() >= 2, "Expected keys to spread across multiple nodes");
    }

    @Test
    void emptyKeyStillReturnsValidNode() {
        ConsistentHashRing ring = new ConsistentHashRing("node-1", "node-2", "node-3");
        String node = ring.getNodeForKey("");
        assertTrue(node.startsWith("node-"));
    }

    @Test
    void virtualNodesPopulatedOnRing() {
        ConsistentHashRing ring = new ConsistentHashRing("node-1", "node-2", "node-3");
        assertTrue(ring.size() > 3);
    }
}
