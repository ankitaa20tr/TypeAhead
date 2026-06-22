package com.typeahead.controller;

import com.typeahead.dto.CacheDebugResponse;
import com.typeahead.service.CacheDebugService;
import com.typeahead.service.MetricsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CacheDebugController {

    private final CacheDebugService cacheDebugService;
    private final MetricsService metricsService;

    public CacheDebugController(CacheDebugService cacheDebugService, MetricsService metricsService) {
        this.cacheDebugService = cacheDebugService;
        this.metricsService = metricsService;
    }

    @GetMapping("/cache/debug")
    public CacheDebugResponse debug(@RequestParam(required = false) String prefix) {
        long start = System.currentTimeMillis();
        metricsService.recordRequest();

        try {
            return cacheDebugService.debug(prefix);
        } finally {
            metricsService.recordLatency(System.currentTimeMillis() - start);
        }
    }
}
