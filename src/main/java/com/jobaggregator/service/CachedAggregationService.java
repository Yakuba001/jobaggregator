package com.jobaggregator.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.jobaggregator.client.model.SearchQuery;
import com.jobaggregator.config.property_reader.model.CacheConfig;
import com.jobaggregator.model.JobOffer;
import com.jobaggregator.service.util.GeneralVocabulary;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

public class CachedAggregationService implements JobAggregatorService {

    private static final Logger log = LoggerFactory.getLogger(CachedAggregationService.class);
    private final JobAggregatorService delegate;
    private final Cache<@NonNull String, List<JobOffer>> cache;

    public CachedAggregationService(JobAggregatorService delegate, CacheConfig cacheConfig) {
        this.delegate = delegate;
        this.cache = Caffeine.newBuilder()
                .maximumSize(cacheConfig.maxSize())
                .expireAfterWrite(Duration.ofMinutes(cacheConfig.ttlMinutes()))
                .build();
    }

    @Override
    public List<JobOffer> fetchJobOffers(SearchQuery query) {
        if (query == null || query.positions() == null || query.positions().isEmpty()) {
            log.warn("Empty search query");
            return List.of();
        }
        String key = buildCacheKey(query);
        List<JobOffer> cachedOffers = cache.get(key, k -> loadFromDelegate(query, k));
        if (cachedOffers == null) {
            log.warn("No cached offers found for key {}", key);
            return List.of();
        }
        return cachedOffers.stream()
                .filter(offer -> GeneralVocabulary.matchesLocation(query, offer))
                .toList();
    }

    private String buildCacheKey(SearchQuery query) {
        return query.positions().stream()
                .filter(p -> p != null && !p.isBlank())
                .map(p -> p.trim().toLowerCase())
                .distinct()
                .sorted()
                .collect(Collectors.joining("|"));
    }

    private List<JobOffer> loadFromDelegate(SearchQuery query, String key) {
        log.info("Cache miss query for key {}", key);
        return delegate.fetchJobOffers(new SearchQuery(query.positions(), null)).stream()
                .sorted(Comparator.comparing(JobOffer::publishedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }
}
