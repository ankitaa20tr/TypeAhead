package com.typeahead.ranking;

import com.typeahead.entity.SearchQuery;

import java.util.List;

public interface RankingStrategy {

    double score(SearchQuery query, List<SearchQuery> batchForNormalization);

    String modeName();
}
