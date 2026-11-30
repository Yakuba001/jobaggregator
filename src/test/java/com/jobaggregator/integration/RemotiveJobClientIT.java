package com.jobaggregator.integration;

import com.jobaggregator.client.RemotiveJobClient;
import com.jobaggregator.model.JobOffer;
import com.jobaggregator.model.remotive.RemotiveResponse;
import com.jobaggregator.server.BaseHttpServer;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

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
        String mockJsonResponse = """
                {
                  "job-count": 1,
                  "jobs": [
                    {
                      "id": 2091165,
                      "url": "https://remotive.com",
                      "title": "Backend Developer",
                      "publication_date": "2026-10-29T18:22:41",
                      "candidate_required_location": "Worldwide",
                      "description": "<p>We\\u2019re looking for a <strong>Back Developer</strong> &amp; architect.</p>"
                    }
                  ]
                }
                """;
        server.createContext("/api/remote-jobs", exchange -> {
            assertThat(exchange.getRequestMethod()).isEqualTo("GET");
            assertThat(exchange.getRequestURI().getQuery()).isEqualTo("search=java+developer");
            assertThat(exchange.getRequestHeaders().getFirst("Accept")).isEqualTo("application/json");
            byte[] responseBytes = mockJsonResponse.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json; charset=UTF-8");
            exchange.sendResponseHeaders(200, responseBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(responseBytes);
            }
        });


        RemotiveResponse response =
                client.fetchJobsJson("http://localhost:" + getPort() +
                        "/api/remote-jobs", "java developer").join();
        List<JobOffer> offers = response.toOffers();

        assertThat(offers).hasSize(1);
        JobOffer jobOffer = offers.getFirst();
        assertThat(jobOffer.title()).isEqualTo("Backend Developer");
        assertThat(jobOffer.location()).isEqualTo("Worldwide");
        assertThat(jobOffer.description()).isEqualTo("We’re looking for a Back Developer & architect.");
    }
}
