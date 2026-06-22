package com.typeahead.controller;

import com.typeahead.dto.SearchRequest;
import com.typeahead.dto.SearchResponse;
import com.typeahead.service.MetricsService;
import com.typeahead.service.SearchService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class SearchController {

    private final SearchService searchService;
    private final MetricsService metricsService;

    public SearchController(SearchService searchService, MetricsService metricsService) {
        this.searchService = searchService;
        this.metricsService = metricsService;
    }

    @PostMapping("/search")
    public SearchResponse search(@RequestBody SearchRequest request) {
        long start = System.currentTimeMillis();
        metricsService.recordRequest();
        metricsService.recordSearch();

        try {
            if (request == null || request.query() == null || request.query().trim().isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "query is required");
            }
            searchService.recordSearch(request.query());
            return new SearchResponse("Searched");
        } finally {
            metricsService.recordLatency(System.currentTimeMillis() - start);
        }
    }
}
