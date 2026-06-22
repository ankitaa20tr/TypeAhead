package com.typeahead.service;

import com.typeahead.cache.CacheCluster;
import com.typeahead.dto.SuggestionDto;
import com.typeahead.entity.SearchQuery;
import com.typeahead.ranking.RankingStrategy;
import com.typeahead.repository.SearchQueryRepository;
import com.typeahead.util.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
public class SuggestionService {

    private static final Logger log = LoggerFactory.getLogger(SuggestionService.class);
    private static final int MAX_SUGGESTIONS = 10;

    private final SearchQueryRepository repository;
    private final CacheCluster cacheCluster;
    private final RankingStrategy rankingStrategy;
    private final MetricsService metricsService;

    public SuggestionService(
            SearchQueryRepository repository,
            CacheCluster cacheCluster,
            RankingStrategy rankingStrategy,
            MetricsService metricsService) {
        this.repository = repository;
        this.cacheCluster = cacheCluster;
        this.rankingStrategy = rankingStrategy;
        this.metricsService = metricsService;
    }

    public List<SuggestionDto> suggest(String rawPrefix) {
        String prefix = StringUtils.normalizePrefix(rawPrefix);

        if (StringUtils.isBlank(prefix)) {
            return List.of();
        }

        String cacheKey = prefix.toLowerCase();

        // 1. check cache
        List<SuggestionDto> cached = cacheCluster.get(cacheKey);
        if (cached != null) {
            log.info("Cache HIT for prefix '{}'", cacheKey);
            metricsService.recordCacheHit();
            return cached;
        }

        // 3. cache miss -> DB
        log.info("Cache MISS for prefix '{}'", cacheKey);
        metricsService.recordCacheMiss();
        metricsService.recordDbRead();

        List<SearchQuery> matches = repository.findByPrefix(prefix);
        List<SuggestionDto> ranked = rankAndLimit(matches);

        // 4. cache result
        cacheCluster.put(cacheKey, ranked);

        return ranked;
    }

    private List<SuggestionDto> rankAndLimit(List<SearchQuery> matches) {
        if (matches.isEmpty()) {
            return List.of();
        }

        log.debug("Ranking {} prefix matches using {} mode", matches.size(), rankingStrategy.modeName());

        return matches.stream()
                .map(q -> new SuggestionDto(q.getQuery(), rankingStrategy.score(q, matches)))
                .sorted(Comparator.comparingDouble(SuggestionDto::score).reversed())
                .limit(MAX_SUGGESTIONS)
                .toList();
    }
}
