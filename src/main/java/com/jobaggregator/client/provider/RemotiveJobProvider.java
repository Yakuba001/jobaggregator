package com.jobaggregator.client.provider;

import com.jobaggregator.client.AbstractJobProvider;
import com.jobaggregator.client.model.SearchQuery;
import com.jobaggregator.config.http.HttpClientProvider;
import com.jobaggregator.config.mapper.ObjectMapperProvider;
import com.jobaggregator.config.property_reader.model.RemotiveJobConfig;
import com.jobaggregator.model.JobOffer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public final class RemotiveJobProvider extends AbstractJobProvider {

    private final String baseUrl;
    private final int handshakeTimeout;

    public RemotiveJobProvider(RemotiveJobConfig config) {
        this(HttpClientProvider.getClient(), ObjectMapperProvider.getJsonMapper(), "JSON", config);
    }

    public RemotiveJobProvider(HttpClient client, ObjectMapper mapper, String formatName, RemotiveJobConfig config) {
        super(client, mapper, formatName);
        this.baseUrl = config.url();
        this.handshakeTimeout = config.handshakeTimeout();
    }

    @Override
    protected List<HttpRequest> buildRequests(SearchQuery query) {
        return query.positions().stream()
                .filter(pos -> pos != null && !pos.isBlank())
                .map(pos -> {
                    URI uri = URI.create(baseUrl + "?search=" + URLEncoder.encode(pos.trim(), StandardCharsets.UTF_8));
                    return HttpRequest.newBuilder()
                            .uri(uri)
                            .timeout(Duration.ofSeconds(handshakeTimeout))
                            .header("Accept", "application/json")
                            .GET()
                            .build();
                })
                .toList();
    }

    @Override
    protected List<JobOffer> extractOffers(JsonNode root) {
        JsonNode items = root.path("jobs");
        List<JobOffer> jobs = new ArrayList<>();
        for (JsonNode job : items) {
            JobOffer offer = new JobOffer(
                    "Remotive job provider",
                    job.path("id").asLong(),
                    job.path("url").asString(),
                    job.path("title").asString(),
                    job.path("description").asString(),
                    job.path("candidate_required_location").asString(),
                    job.path("publication_date").asString());
            jobs.add(offer);
        }
        return jobs;
    }
}
