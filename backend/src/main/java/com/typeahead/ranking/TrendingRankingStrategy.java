package com.typeahead.ranking;

import com.typeahead.entity.SearchQuery;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Blends long-term popularity (total_count) with short-term activity (recent_count).
 * Normalization keeps both signals on 0-1 scale before weighting.
 */
@Component
public class TrendingRankingStrategy implements RankingStrategy {

    private static final Logger log = LoggerFactory.getLogger(TrendingRankingStrategy.class);

    private static final double TOTAL_WEIGHT = 0.7;
    private static final double RECENT_WEIGHT = 0.3;

    @Override
    public double score(SearchQuery query, List<SearchQuery> batchForNormalization) {
        double maxTotal = batchForNormalization.stream()
                .mapToLong(SearchQuery::getTotalCount)
                .max()
                .orElse(1L);
        double maxRecent = batchForNormalization.stream()
                .mapToDouble(SearchQuery::getRecentCount)
                .max()
                .orElse(1.0);

        double normTotal = maxTotal == 0 ? 0 : query.getTotalCount() / maxTotal;
        double normRecent = maxRecent == 0 ? 0 : query.getRecentCount() / maxRecent;

        double s = (TOTAL_WEIGHT * normTotal) + (RECENT_WEIGHT * normRecent);
        log.trace("Trending score for '{}': total={}, recent={}, final={}",
                query.getQuery(), normTotal, normRecent, s);
        return s;
    }

    @Override
    public String modeName() {
        return "trending";
    }
}
