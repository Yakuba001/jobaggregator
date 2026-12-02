package com.jobaggregator.client;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class JobClientRegistry {

    private static final List<JobClient> clients = List.of(
            new RemotiveJobClient(),
            new RemoteOkJobClient(),
            new DouJobClient()
    );

    public static JobClient getClient(String url) {
        return clients.stream()
                .filter(client -> client.supports(url))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Client not found: " + url));
    }

    public static Map<String, JobClient> mapUrlsToClient(List<String> urls) {
        return urls.stream()
                .distinct()
                .collect(Collectors.toMap(url -> url, JobClientRegistry::getClient));
    }
}
