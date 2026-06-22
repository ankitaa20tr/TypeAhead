package com.typeahead.service;

import com.typeahead.cache.CacheCluster;
import com.typeahead.dto.CacheDebugResponse;
import com.typeahead.util.StringUtils;
import org.springframework.stereotype.Service;

@Service
public class CacheDebugService {

    private final CacheCluster cacheCluster;

    public CacheDebugService(CacheCluster cacheCluster) {
        this.cacheCluster = cacheCluster;
    }

    public CacheDebugResponse debug(String rawPrefix) {
        String prefix = StringUtils.normalizePrefix(rawPrefix);
        if (StringUtils.isBlank(prefix)) {
            prefix = "";
        }

        String key = prefix.toLowerCase();
        String nodeId = cacheCluster.resolveNodeId(key);
        boolean hit = cacheCluster.isCached(key);

        return new CacheDebugResponse(nodeId, hit, key);
    }
}
