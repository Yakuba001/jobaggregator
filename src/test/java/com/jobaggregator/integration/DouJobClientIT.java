package com.jobaggregator.integration;

import com.jobaggregator.client.DouJobClient;
import com.jobaggregator.model.JobOffer;
import com.jobaggregator.model.remotive.RawResponse;
import com.jobaggregator.server.BaseHttpServer;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class DouJobClientIT extends BaseHttpServer {

    private static HttpServer server;
    private static DouJobClient douJobClient;

    @BeforeAll
    static void setUp() {
        douJobClient = new DouJobClient(Duration.ZERO);
        server = getServer();
    }

    @AfterEach
    void tearDown() {
        safeRemoveContext("/vacancies/");
        safeRemoveContext("/vacancies/xhr-load/");
    }

    @Test
    void fetchJobs_shouldFetchAndParseVacanciesFromAllPages() {
        String baseUrl = "http://localhost:" + getPort() + "/vacancies/";
        String mockPageOneHtml = loadJson("dou-page-one.html");
        String mockPageTwoJson = loadJson("dou-page-two-xhr.json");

        server.createContext("/vacancies/", exchange -> {
            assertEquals("GET", exchange.getRequestMethod());

            exchange.getResponseHeaders().add("Set-Cookie", "csrftoken=test-csrf-token-123; Path=/");
            exchange.getResponseHeaders().add("Content-Type", "text/html; charset=UTF-8");

            byte[] bytes = mockPageOneHtml.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            try (var os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.createContext("/vacancies/xhr-load/", exchange -> {
            assertEquals("POST", exchange.getRequestMethod());

            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(body.contains("csrfmiddlewaretoken=test-csrf-token-123"), "Не передан CSRF-токен");
            assertTrue(body.contains("count=20"), "Неверное смещение пагинации");

            exchange.getResponseHeaders().add("Content-Type", "application/json; charset=UTF-8");
            byte[] bytes = mockPageTwoJson.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            try (var os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        List<CompletableFuture<RawResponse>> futures = douJobClient.fetchJobsJson(baseUrl, List.of("Java"));
        List<JobOffer> offers = futures.stream()
                .map(CompletableFuture::join)
                .flatMap(raw -> raw.toOffers().stream())
                .toList();

        assertEquals(2, offers.size());
        JobOffer first = offers.getFirst();
        assertEquals("Senior Java Developer", first.title());
        assertEquals("https://dou.ua", first.url());
        assertEquals("Київ, віддалено", first.location());

        JobOffer second = offers.get(1);
        assertEquals("Middle Java Engineer", second.title());
        assertEquals("Without location", second.location());
    }

    private void safeRemoveContext(String path) {
        try {
            server.removeContext(path);
        } catch (IllegalArgumentException ignored) {}
    }
}
