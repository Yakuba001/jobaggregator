package com.jobaggregator.integration;

import com.jobaggregator.client.RemoteOkJobClient;
import com.jobaggregator.model.JobOffer;
import com.jobaggregator.model.remotive.RemotiveResponse;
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
        String mockJsonResponse = """
            [
              {
                "last_updated": 1796013638,
                "legal": "API Terms of Service: Please link back to Remote OK"
              },
              {
                "id": "1138346",
                "date": "2026-11-29T04:40:42+00:00",
                "company": "Tomra",
                "position": "Java Backend Developer",
                "tags": ["java", "spring", "backend"],
                "location": "Worldwide",
                "url": "https://remoteok.com",
                "description": "<p>We\\u2019re looking for a <strong>Java Developer</strong> &amp; architect.</p>"
              },
              {
                "id": "1138347",
                "date": "2026-11-29T05:00:00+00:00",
                "company": "OtherCorp",
                "position": "Sales Manager",
                "tags": ["sales", "marketing"],
                "location": "US Only",
                "url": "https://remoteok.com",
                "description": "<p>Not a tech role.</p>"
              }
            ]
            """;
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


        RemotiveResponse response =
                client.fetchJobsJson("http://localhost:" + getPort() + "/api/remote-ok-jobs").join();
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
