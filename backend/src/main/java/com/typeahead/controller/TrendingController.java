package com.typeahead.controller;

import com.typeahead.dto.TrendingItemDto;
import com.typeahead.service.MetricsService;
import com.typeahead.service.TrendingService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class TrendingController {

    private final TrendingService trendingService;
    private final MetricsService metricsService;

    public TrendingController(TrendingService trendingService, MetricsService metricsService) {
        this.trendingService = trendingService;
        this.metricsService = metricsService;
    }

    @GetMapping("/trending")
    public List<TrendingItemDto> trending() {
        long start = System.currentTimeMillis();
        metricsService.recordRequest();

        try {
            return trendingService.getTrending();
        } finally {
            metricsService.recordLatency(System.currentTimeMillis() - start);
        }
    }
}
