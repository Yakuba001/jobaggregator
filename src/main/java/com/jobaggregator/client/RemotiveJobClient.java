package com.jobaggregator.client;

import com.jobaggregator.model.remotive.RawResponse;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class RemotiveJobClient extends AbstractAggregator implements JobClient {

    @Override
    public boolean supports(String url) {
        return url != null && url.startsWith("https://remotive.com/api/remote-jobs");
    }

    @Override
    public List<CompletableFuture<RawResponse>> fetchJobsJson(String url, List<String> params) {
        List<URI> uris = params.stream()
                .map(param -> URI.create(url + "?search=" + URLEncoder.encode(param, StandardCharsets.UTF_8)))
                .toList();
        return fetchJobs(uris);
    }

    @Override
    protected RawResponse mappingLogic(String responseBody) {
        return mapper.readValue(responseBody, RawResponse.class);
    }
}
