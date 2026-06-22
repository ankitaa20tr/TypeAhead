package com.typeahead.controller;

import com.typeahead.dto.SuggestionDto;
import com.typeahead.service.MetricsService;
import com.typeahead.service.SuggestionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class SuggestController {

    private final SuggestionService suggestionService;
    private final MetricsService metricsService;

    public SuggestController(SuggestionService suggestionService, MetricsService metricsService) {
        this.suggestionService = suggestionService;
        this.metricsService = metricsService;
    }

    @GetMapping("/suggest")
    public List<SuggestionDto> suggest(@RequestParam(required = false) String q) {
        long start = System.currentTimeMillis();
        metricsService.recordRequest();
        metricsService.recordSuggest();

        try {
            return suggestionService.suggest(q);
        } finally {
            metricsService.recordLatency(System.currentTimeMillis() - start);
        }
    }
}
