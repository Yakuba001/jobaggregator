package com.jobaggregator;

import com.jobaggregator.client.RemoteOkJobClient;
import com.jobaggregator.client.RemotiveJobClient;
import com.jobaggregator.http.HttpClientProvider;
import com.jobaggregator.model.remotive.RemotiveResponse;
import com.jobaggregator.output.ConsolePrinter;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class Main {

    private static final String REMOTIVE_URL = "https://remotive.com/api/remote-jobs";
    private static final String REMOTE_OK_URL = "https://remoteok.com/api";

    static void main() {
        RemotiveJobClient remotiveJobClient = new RemotiveJobClient();
        List<String> queries = List.of(REMOTIVE_URL, "Java", "Python");
        List<CompletableFuture<RemotiveResponse>> allRequests = queries.stream()
                .map(query -> remotiveJobClient.fetchJobsJson(REMOTIVE_URL, query))
                .toList();
        List<RemotiveResponse> allResults = allRequests.stream()
                .map(CompletableFuture::join)
                .toList();
        ConsolePrinter.print(allResults);

        RemoteOkJobClient rOk = new RemoteOkJobClient();
        CompletableFuture<RemotiveResponse> rOkResponse = rOk.fetchJobsJson(REMOTE_OK_URL);

        RemotiveResponse rOkResult = rOkResponse.join();
        ConsolePrinter.print(rOkResult);

        HttpClientProvider.shutdown();
    }
}
