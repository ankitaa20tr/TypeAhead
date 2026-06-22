package com.typeahead.ranking;

import com.typeahead.entity.SearchQuery;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Simple popularity ranking - total search count is the score.
 */
@Component
public class BasicRankingStrategy implements RankingStrategy {

    private static final Logger log = LoggerFactory.getLogger(BasicRankingStrategy.class);

    @Override
    public double score(SearchQuery query, List<SearchQuery> batchForNormalization) {
        double s = query.getTotalCount();
        log.trace("Basic score for '{}': {}", query.getQuery(), s);
        return s;
    }

    @Override
    public String modeName() {
        return "basic";
    }
}
