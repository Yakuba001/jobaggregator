package com.jobaggregator.client;

import com.jobaggregator.model.remotive.RemotiveResponse;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;

public final class RemotiveJobClient extends AbstractAggregator {

    public CompletableFuture<RemotiveResponse> fetchJobsJson(String url, String query) {
        String encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8);
        URI uri = URI.create(url + "?search=" + encodedQuery);
        return fetchJobs(uri);
    }

    @Override
    RemotiveResponse fetchLogic(String responseBody) {
        return mapper.readValue(responseBody, RemotiveResponse.class);
    }
}
