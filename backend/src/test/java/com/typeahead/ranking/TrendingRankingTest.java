package com.typeahead.ranking;

import com.typeahead.entity.SearchQuery;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TrendingRankingTest {

    private final TrendingRankingStrategy strategy = new TrendingRankingStrategy();

    @Test
    void higherRecentCountBoostsScoreInTrendingMode() {
        SearchQuery popular = new SearchQuery("laptop", 1000);
        popular.setRecentCount(10);

        SearchQuery trending = new SearchQuery("iphone", 1000);
        trending.setRecentCount(900);

        List<SearchQuery> batch = List.of(popular, trending);

        assertTrue(strategy.score(trending, batch) > strategy.score(popular, batch));
    }

    @Test
    void totalCountStillMatters() {
        SearchQuery a = new SearchQuery("a", 100);
        a.setRecentCount(50);
        SearchQuery b = new SearchQuery("b", 10);
        b.setRecentCount(50);

        List<SearchQuery> batch = List.of(a, b);
        assertTrue(strategy.score(a, batch) > strategy.score(b, batch));
    }

    @Test
    void modeNameIsTrending() {
        assertEquals("trending", strategy.modeName());
    }
}
