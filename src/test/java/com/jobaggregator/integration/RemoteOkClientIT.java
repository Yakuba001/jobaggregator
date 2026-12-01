package com.jobaggregator.integration;

import com.jobaggregator.client.RemoteOkJobClient;
import com.jobaggregator.model.JobOffer;
import com.jobaggregator.model.remotive.RawResponse;
import com.jobaggregator.server.BaseHttpServer;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class RemoteOkClientIT extends BaseHttpServer {

    private static RemoteOkJobClient client;
    private static HttpServer server;

    @BeforeAll
    static void setUp() {
        client = new RemoteOkJobClient();
        server = getServer();
    }

    @Test
    void fetchJobs_shouldFetchParseAndCleanHtml_whenResponseIsOk() {
        String mockJsonResponse = loadJson("remote-ok.json");

        server.createContext("/api/remote-ok-jobs", exchange -> {
            assertThat(exchange.getRequestMethod()).isEqualTo("GET");
            assertThat(exchange.getRequestHeaders().getFirst("User-Agent")).isNotBlank();

            byte[] responseBytes = mockJsonResponse.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json; charset=UTF-8");
            exchange.sendResponseHeaders(200, responseBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(responseBytes);
            }
        });

        RawResponse response =
                client.fetchJobsJson("http://localhost:" + getPort() + "/api/remote-ok-jobs", List.of())
                        .getFirst().join();
        List<JobOffer> offers = response.toOffers();

        assertThat(offers).hasSize(1);
        JobOffer jobOffer = offers.getFirst();
        assertThat(jobOffer.title()).isEqualTo("Java Backend Developer");
        assertThat(jobOffer.location()).isEqualTo("Worldwide");
        assertThat(jobOffer.description()).isEqualTo("We’re looking for a Java Developer & architect.");
        assertThat(jobOffer.publishedAt())
                .isEqualTo(LocalDateTime.of(2026, 11, 29, 4, 40, 42));
    }
}
