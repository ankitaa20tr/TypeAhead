package com.typeahead.loader;

import com.typeahead.entity.SearchQuery;
import com.typeahead.repository.SearchQueryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads seed CSV only when DB is empty so restarts don't duplicate data.
 */
@Component
public class CsvDatasetLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CsvDatasetLoader.class);

    private final SearchQueryRepository repository;
    private final Resource csvResource;

    public CsvDatasetLoader(
            SearchQueryRepository repository,
            @Value("${dataset.csv-path}") Resource csvResource) {
        this.repository = repository;
        this.csvResource = csvResource;
    }

    @Override
    public void run(String... args) throws Exception {
        if (repository.count() > 0) {
            log.info("search_queries already populated, skipping CSV load");
            return;
        }

        log.info("Loading dataset from {}", csvResource.getFilename());
        List<SearchQuery> batch = new ArrayList<>();

        try (var reader = new BufferedReader(
                new InputStreamReader(csvResource.getInputStream(), StandardCharsets.UTF_8))) {

            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split(",", 2);
                if (parts.length < 2) {
                    continue;
                }
                String query = parts[0].trim();
                long count = Long.parseLong(parts[1].trim());

                SearchQuery sq = new SearchQuery(query, count);
                sq.setRecentCount(count * 0.1); // seed some recent activity
                batch.add(sq);
            }
        }

        repository.saveAll(batch);
        log.info("Bulk inserted {} queries from CSV", batch.size());
    }
}
