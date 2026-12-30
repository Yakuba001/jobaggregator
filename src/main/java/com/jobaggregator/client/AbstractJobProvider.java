package com.jobaggregator.client;

import com.jobaggregator.client.model.SearchQuery;
import com.jobaggregator.client.provider.JobOfferProvider;
import com.jobaggregator.model.JobOffer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public abstract class AbstractJobProvider implements JobOfferProvider {

    protected final Logger log = LoggerFactory.getLogger(getClass());
    private final HttpClient client;
    protected final ObjectMapper mapper;
    private final String formatName;

    protected AbstractJobProvider(HttpClient client, ObjectMapper mapper, String formatName) {
        this.client = Objects.requireNonNull(client, "Http client cannot be null");
        this.mapper = Objects.requireNonNull(mapper, "ObjectMapper cannot be null");
        this.formatName = Objects.requireNonNull(formatName, "Format name cannot be null");
    }

    @Override
    public final List<JobOffer> fetchJobs(SearchQuery query) {
        List<CompletableFuture<List<JobOffer>>> futures = buildRequests(query).stream()
                .map(request ->
                        client.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                                .thenApply(response ->
                                {
                                    if (response.statusCode() != 200) {
                                        log.warn("Response code is not 200, current code is:{}", response.statusCode());
                                        return List.<JobOffer>of();
                                    }
                                    return mapToJob(response.body());
                                })
                                .exceptionally(ex -> {
                                    log.warn("Error while fetching jobs by uri:{}", request.uri(), ex);
                                    return List.of();
                                }))
                .toList();
        return futures.stream()
                .map(CompletableFuture::join)
                .flatMap(Collection::stream)
                .distinct()
                .toList();
    }

    @Override
    public final List<JobOffer> mapToJob(String body) {
        try {
            JsonNode root = mapper.readTree(body);
            return extractOffers(root);
        } catch (JacksonException e) {
            log.warn("Failed to parse {} response", formatName, e);
            return List.of();
        }
    }

    protected abstract List<HttpRequest> buildRequests(SearchQuery query);
    protected abstract List<JobOffer> extractOffers(JsonNode root);
}
