package com.typeahead.dto;

public record CacheDebugResponse(String cacheNode, boolean cacheHit, String key) {
}
