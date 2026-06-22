package com.typeahead.scheduler;

import com.typeahead.repository.SearchQueryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Simulates a rolling 24-hour window by decaying recent_count every 30 minutes.
 * Without decay, old spikes would dominate trending forever. Multiplying by 0.9
 * repeatedly means activity from ~24h ago contributes much less than fresh searches.
 */
@Component
public class RecentCountDecayScheduler {

    private static final Logger log = LoggerFactory.getLogger(RecentCountDecayScheduler.class);

    private final SearchQueryRepository repository;
    private final double decayFactor;

    public RecentCountDecayScheduler(
            SearchQueryRepository repository,
            @Value("${recent.decay.factor:0.9}") double decayFactor) {
        this.repository = repository;
        this.decayFactor = decayFactor;
    }

    @Scheduled(fixedDelayString = "${recent.decay.interval-ms:1800000}")
    @Transactional
    public void decayRecentCounts() {
        int updated = repository.applyRecentCountDecay(decayFactor);
        log.info("Applied recent_count decay (factor={}), rows affected={}", decayFactor, updated);
    }
}
