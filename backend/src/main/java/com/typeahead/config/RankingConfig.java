package com.typeahead.config;

import com.typeahead.ranking.BasicRankingStrategy;
import com.typeahead.ranking.RankingStrategy;
import com.typeahead.ranking.TrendingRankingStrategy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RankingConfig {

    @Bean
    public RankingStrategy rankingStrategy(
            @Value("${ranking.mode:basic}") String mode,
            BasicRankingStrategy basic,
            TrendingRankingStrategy trending) {

        if ("trending".equalsIgnoreCase(mode)) {
            return trending;
        }
        return basic;
    }
}
