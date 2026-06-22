package com.typeahead.controller;

import com.typeahead.dto.MetricsResponse;
import com.typeahead.service.MetricsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MetricsController {

    private final MetricsService metricsService;

    public MetricsController(MetricsService metricsService) {
        this.metricsService = metricsService;
    }

    @GetMapping("/metrics")
    public MetricsResponse metrics() {
        metricsService.recordRequest();
        return metricsService.snapshot();
    }
}
