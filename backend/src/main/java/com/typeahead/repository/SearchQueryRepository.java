package com.typeahead.repository;

import com.typeahead.entity.SearchQuery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SearchQueryRepository extends JpaRepository<SearchQuery, Long> {

    Optional<SearchQuery> findByQueryIgnoreCase(String query);

    // prefix match - case insensitive via LOWER
    @Query("SELECT s FROM SearchQuery s WHERE LOWER(s.query) LIKE LOWER(CONCAT(:prefix, '%'))")
    List<SearchQuery> findByPrefix(@Param("prefix") String prefix);

    @Query("SELECT s FROM SearchQuery s ORDER BY s.recentCount DESC")
    List<SearchQuery> findTopTrending(org.springframework.data.domain.Pageable pageable);

    @Modifying
    @Query("UPDATE SearchQuery s SET s.recentCount = s.recentCount * :factor WHERE s.recentCount > 0")
    int applyRecentCountDecay(@Param("factor") double factor);

    long count();
}
