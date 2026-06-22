package com.typeahead.service;

import com.typeahead.dto.TrendingItemDto;
import com.typeahead.repository.SearchQueryRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TrendingService {

    private static final int TOP_N = 10;

    private final SearchQueryRepository repository;
    private final MetricsService metricsService;

    public TrendingService(SearchQueryRepository repository, MetricsService metricsService) {
        this.repository = repository;
        this.metricsService = metricsService;
    }

    public List<TrendingItemDto> getTrending() {
        metricsService.recordDbRead();
        return repository.findTopTrending(PageRequest.of(0, TOP_N)).stream()
                .map(q -> new TrendingItemDto(q.getQuery(), q.getRecentCount(), q.getTotalCount()))
                .toList();
    }
}
