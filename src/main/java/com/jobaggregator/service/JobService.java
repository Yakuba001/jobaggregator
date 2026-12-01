package com.jobaggregator.service;

import com.jobaggregator.client.JobClient;
import com.jobaggregator.client.JobClientRegistry;
import com.jobaggregator.input.UrlAggregator;
import com.jobaggregator.model.remotive.RawResponse;
import com.jobaggregator.output.ConsolePrinter;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public final class JobService {

    private static Map<String, JobClient> clientsMap;

    public static void initAggregator(List<String> queries) {
        if (clientsMap == null) clientsMap = JobClientRegistry.mapUrlsToClient(UrlAggregator.fetchUrls());
        List<CompletableFuture<RawResponse>> allFutures = clientsMap.entrySet().stream()
                .flatMap(entry -> entry.getValue().fetchJobsJson(entry.getKey(), queries).stream())
                .toList();
        List<RawResponse> resultList = allFutures.stream()
                .map(CompletableFuture::join)
                .toList();
        ConsolePrinter.print(resultList);
    }
}
