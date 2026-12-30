package com.jobaggregator.service;

import com.jobaggregator.client.provider.JobOfferProvider;
import com.jobaggregator.client.model.SearchQuery;
import com.jobaggregator.config.property_reader.model.AggregationConfig;
import com.jobaggregator.model.JobOffer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

public final class AggregationService implements JobAggregatorService {

    private static final Logger log = LoggerFactory.getLogger(AggregationService.class);
    private final ExecutorService executor;
    private final List<JobOfferProvider> providers;
    private final int timeout;

    public AggregationService(ExecutorService executor, List<JobOfferProvider> providers, AggregationConfig config) {
        this.executor = Objects.requireNonNull(executor);
        this.providers = providers == null ? List.of() : List.copyOf(providers);
        this.timeout = config.timeout();
    }

    @Override
    public List<JobOffer> fetchJobOffers(SearchQuery query) {
        if (!isQueryCorrect(query)) {
            return List.of();
        }
        List<CompletableFuture<List<JobOffer>>> futures = providers.stream()
                .map(provider -> CompletableFuture
                        .supplyAsync(() -> provider.fetchJobs(query), executor)
                        .orTimeout(timeout, TimeUnit.MILLISECONDS)
                        .exceptionally(ex -> {
                            log.warn("Provider:{}, finished with error:{}",
                                    provider.getClass().getSimpleName(),
                                    ex.getMessage(),
                                    ex);
                            return List.of();
                        }))
                .toList();
        return futures.stream()
                .map(CompletableFuture::join)
                .filter(Objects::nonNull)
                .flatMap(List::stream)
                .filter(offer -> matchesQuery(query, offer))
                .toList();
    }

    private boolean matchesQuery(SearchQuery query, JobOffer jobOffer) {
        if (query == null || query.positions() == null || query.positions().isEmpty()) {
            return true;
        }
        if (jobOffer == null || jobOffer.title() == null || jobOffer.title().isBlank()) {
            return false;
        }
        String titleLower = jobOffer.title().toLowerCase();
        return query.positions().stream()
                .filter(pos -> pos != null && !pos.isBlank())
                .anyMatch(pos -> titleLower.contains(pos.toLowerCase()));
    }

    private boolean isQueryCorrect(SearchQuery query) {
        if (query == null) {
            log.warn("Query is null");
            return false;
        }
        if (query.positions() == null || query.positions().isEmpty()) {
            log.warn("Query positions is null or empty");
            return false;
        }
        return true;
    }
}
