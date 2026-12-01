package com.jobaggregator.client;

import com.jobaggregator.model.remotive.RawResponse;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface JobClient {

    boolean supports(String url);
    List<CompletableFuture<RawResponse>> fetchJobsJson(String url, List<String> params);
}
