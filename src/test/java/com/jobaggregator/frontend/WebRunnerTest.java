package com.jobaggregator.frontend;

import com.jobaggregator.client.model.SearchQuery;
import com.jobaggregator.config.http.HttpClientProvider;
import com.jobaggregator.config.property_reader.AppConfig;
import com.jobaggregator.config.property_reader.model.ServerConfig;
import com.jobaggregator.model.JobOffer;
import com.jobaggregator.service.JobAggregatorService;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

public class WebRunnerTest {

    private CountDownLatch shutdownLatch;
    private HttpServer server;
    private JobAggregatorService service;

    private final HttpClient client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
    private String baseUrl;
    private int port;

    @BeforeEach
    void setUp() {
        ServerConfig config = ServerConfig.from(AppConfig.loadProperty("config.properties"));
        shutdownLatch = new CountDownLatch(1);
        service = Mockito.mock(JobAggregatorService.class);
        WebRunner webRunner = new WebRunner(config, service, () -> shutdownLatch.countDown());
        server = webRunner.start(0);

        baseUrl = config.baseUrl();
        port = server.getAddress().getPort();
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void validMainRequest_shouldReturn200StatusCode() throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + port + "/"))
                .build();

        HttpResponse<String> response = HttpClientProvider.getClient()
                .send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        int statusCode = response.statusCode();

        assertThat(statusCode).isEqualTo(200);
    }

    @Test
    void validShutdownRequest_shouldReturn200StatusCode() throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + port + "/shutdown"))
                .build();

        HttpResponse<String> response = HttpClientProvider.getClient()
                .send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        int statusCode = response.statusCode();
        boolean completed = shutdownLatch.await(1, TimeUnit.SECONDS);

        assertThat(statusCode).isEqualTo(200);
        assertThat(completed).isTrue();
    }

    @Test
    void invalidRequest_shouldReturn404StatusCode() throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + port + "/main"))
                .build();

        HttpResponse<String> response = HttpClientProvider.getClient()
                .send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        int statusCode = response.statusCode();

        assertThat(statusCode).isEqualTo(404);
    }

    @Test
    void redirectWithCorrectRequestPath_shouldReturn302StatusCode() throws IOException, InterruptedException {
        String invalidRequestAttr = "/?q=dev%2C++++++++++++++++++++++go";
        String validRequest = "/?q=dev%2C+go";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + port + invalidRequestAttr))
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        int statusCode = response.statusCode();
        String location = response.headers().firstValue("Location").orElse(null);

        assertThat(statusCode).isEqualTo(302);
        assertThat(location).isNotNull();
        assertThat(location).isEqualTo(validRequest);
    }

    @Test
    void validRequestWithAttr_shouldReturn200AndFormattedBody() throws IOException, InterruptedException {
        JobOffer offer = new JobOffer(
                "<script>alert(1)</script>",
                1L,
                "localhost",
                "java",
                "desc",
                "remote",
                null);
        when(service.fetchJobOffers(any(SearchQuery.class))).thenReturn(List.of(offer));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + port + "/?q=java"))
                .GET()
                .build();
        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        int statusCode = response.statusCode();
        String body = response.body();

        assertThat(statusCode).isEqualTo(200);
        assertThat(body).isNotNull();
        assertThat(body)
                .contains("&lt;script&gt;alert(1)&lt;/script&gt;")
                .doesNotContain("<script>alert(1)</script>");
    }

    @Test
    void redirectWithLocation_shouldPreserveLocationInRedirectUrl() throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + port + "/?q=dev%2C+++go&location=Remote"))
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertThat(response.statusCode()).isEqualTo(302);
        assertThat(response.headers().firstValue("Location").orElse(null))
                .isEqualTo("/?q=dev%2C+go&location=Remote");
    }

    @Test
    void validRequestWithLocation_shouldPassLocationToServiceAndRenderInHtml() throws IOException, InterruptedException {
        when(service.fetchJobOffers(new SearchQuery(List.of("java"), "Kyiv"))).thenReturn(List.of());

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + port + "/?q=java&location=Kyiv"))
                .GET()
                .build();
        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("value=\"Kyiv\"");
    }
}
