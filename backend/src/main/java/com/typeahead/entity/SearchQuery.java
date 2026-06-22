package com.typeahead.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "search_queries", indexes = {
        @Index(name = "idx_search_queries_query", columnList = "query")
})
public class SearchQuery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String query;

    @Column(name = "total_count", nullable = false)
    private long totalCount = 0;

    @Column(name = "recent_count", nullable = false)
    private double recentCount = 0;

    @Column(name = "last_searched_at")
    private Instant lastSearchedAt;

    public SearchQuery() {
    }

    public SearchQuery(String query, long totalCount) {
        this.query = query;
        this.totalCount = totalCount;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getQuery() {
        return query;
    }

    public void setQuery(String query) {
        this.query = query;
    }

    public long getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(long totalCount) {
        this.totalCount = totalCount;
    }

    public double getRecentCount() {
        return recentCount;
    }

    public void setRecentCount(double recentCount) {
        this.recentCount = recentCount;
    }

    public Instant getLastSearchedAt() {
        return lastSearchedAt;
    }

    public void setLastSearchedAt(Instant lastSearchedAt) {
        this.lastSearchedAt = lastSearchedAt;
    }
}
