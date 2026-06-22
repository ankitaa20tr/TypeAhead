package com.typeahead.service;

import com.typeahead.cache.CacheCluster;
import com.typeahead.dto.SuggestionDto;
import com.typeahead.entity.SearchQuery;
import com.typeahead.ranking.BasicRankingStrategy;
import com.typeahead.repository.SearchQueryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SuggestionServiceTest {

    @Mock
    private SearchQueryRepository repository;

    private MetricsService metricsService;

    private CacheCluster cacheCluster;
    private SuggestionService suggestionService;

    @BeforeEach
    void setUp() {
        metricsService = new MetricsService();
        cacheCluster = new CacheCluster(5);
        suggestionService = new SuggestionService(
                repository,
                cacheCluster,
                new BasicRankingStrategy(),
                metricsService
        );
    }

    @Test
    void emptyPrefixReturnsEmptyList() {
        assertTrue(suggestionService.suggest("").isEmpty());
        assertTrue(suggestionService.suggest("   ").isEmpty());
        verifyNoInteractions(repository);
    }

    @Test
    void cacheMissQueriesDbAndCachesResult() {
        SearchQuery q1 = new SearchQuery("iphone", 100);
        SearchQuery q2 = new SearchQuery("iphone 15", 80);
        when(repository.findByPrefix("iph")).thenReturn(List.of(q1, q2));

        List<SuggestionDto> first = suggestionService.suggest("iph");
        assertEquals(2, first.size());
        assertEquals("iphone", first.get(0).query());
        verify(repository, times(1)).findByPrefix("iph");
        assertTrue(metricsService.snapshot().cacheMisses() >= 1);

        List<SuggestionDto> second = suggestionService.suggest("iph");
        assertEquals(2, second.size());
        verify(repository, times(1)).findByPrefix("iph");
        assertTrue(metricsService.snapshot().cacheHits() >= 1);
    }

    @Test
    void mixedCasePrefixWorks() {
        when(repository.findByPrefix(anyString())).thenReturn(List.of(new SearchQuery("iphone", 50)));
        List<SuggestionDto> result = suggestionService.suggest("IPH");
        assertEquals(1, result.size());
        verify(repository).findByPrefix("IPH");
    }

    @Test
    void limitsToTenResults() {
        List<SearchQuery> many = java.util.stream.IntStream.range(0, 15)
                .mapToObj(i -> new SearchQuery("iph-" + i, i))
                .toList();
        when(repository.findByPrefix("iph")).thenReturn(many);

        assertEquals(10, suggestionService.suggest("iph").size());
    }
}
