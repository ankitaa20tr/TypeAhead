package com.typeahead.service;

import com.typeahead.entity.SearchQuery;
import com.typeahead.repository.SearchQueryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BatchWriterTest {

    @Mock
    private SearchQueryRepository repository;

    private MetricsService metricsService;

    private SearchBufferService bufferService;

    @BeforeEach
    void setUp() {
        metricsService = new MetricsService();
        bufferService = new SearchBufferService(repository, metricsService, 1000);
    }

    @Test
    void aggregatesDuplicateSearchesOnFlush() {
        bufferService.recordSearch("iphone");
        bufferService.recordSearch("iphone");
        bufferService.recordSearch("iphone");

        when(repository.findByQueryIgnoreCase("iphone")).thenReturn(Optional.empty());

        bufferService.flush();

        ArgumentCaptor<SearchQuery> captor = ArgumentCaptor.forClass(SearchQuery.class);
        verify(repository).save(captor.capture());
        assertEquals(3, captor.getValue().getTotalCount());
        assertTrue(metricsService.snapshot().dbWrites() >= 1);
    }

    @Test
    void incrementsExistingQuery() {
        SearchQuery existing = new SearchQuery("ipad", 100);
        when(repository.findByQueryIgnoreCase("ipad")).thenReturn(Optional.of(existing));

        bufferService.recordSearch("ipad");
        bufferService.recordSearch("ipad");
        bufferService.flush();

        assertEquals(102, existing.getTotalCount());
        assertEquals(2, existing.getRecentCount(), 0.001);
        verify(repository).save(existing);
    }

    @Test
    void normalizesQueryCase() {
        bufferService.recordSearch("  MacBook  ");
        when(repository.findByQueryIgnoreCase("macbook")).thenReturn(Optional.empty());

        bufferService.flush();

        ArgumentCaptor<SearchQuery> captor = ArgumentCaptor.forClass(SearchQuery.class);
        verify(repository).save(captor.capture());
        assertEquals("macbook", captor.getValue().getQuery());
    }
}
