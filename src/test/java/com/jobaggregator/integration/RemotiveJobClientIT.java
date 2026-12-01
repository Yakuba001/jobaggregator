package com.jobaggregator.integration;

import com.jobaggregator.client.RemotiveJobClient;
import com.jobaggregator.model.JobOffer;
import com.jobaggregator.model.remotive.RawResponse;
import com.jobaggregator.server.BaseHttpServer;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;

public class RemotiveJobClientIT extends BaseHttpServer {

    private static RemotiveJobClient client;
    private static HttpServer server;

    @BeforeAll
    static void setUp() {
        client = new RemotiveJobClient();
        server = getServer();
    }

    @Test
    void fetchJobs_shouldFetchParseAndCleanHtml_whenResponseIsOk() {
        String mockJsonResponse = loadJson("remotive.json");

        List<String> receivedQueries = new ArrayList<>();
        server.createContext("/api/remote-jobs", exchange -> {
            assertThat(exchange.getRequestMethod()).isEqualTo("GET");
            assertThat(exchange.getRequestHeaders().getFirst("Accept")).isEqualTo("application/json");
            receivedQueries.add(exchange.getRequestURI().getQuery());

            byte[] responseBytes = mockJsonResponse.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json; charset=UTF-8");
            exchange.sendResponseHeaders(200, responseBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(responseBytes);
            }
        });

        List<RawResponse> responses = client.fetchJobsJson(
                        "http://localhost:" + getPort() + "/api/remote-jobs",
                        List.of("Java", "Developer")
                ).stream()
                .map(CompletableFuture::join)
                .toList();

        List<JobOffer> offers = responses.stream()
                .flatMap(rawResponse -> rawResponse.toOffers().stream())
                .toList();

        assertThat(receivedQueries).containsExactlyInAnyOrder("search=Java", "search=Developer");
        assertThat(offers).hasSize(2);

        JobOffer jobOffer = offers.getFirst();
        assertThat(jobOffer.title()).isEqualTo("Backend Developer");
        assertThat(jobOffer.location()).isEqualTo("Worldwide");
        assertThat(jobOffer.description()).isEqualTo("We’re looking for a Back Developer & architect.");
    }
}
