package com.jobaggregator.client;

import com.jobaggregator.http.HttpClientProvider;
import com.jobaggregator.http.mapper.ObjectMapperProvider;
import com.jobaggregator.model.remotive.RawResponse;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public abstract class AbstractAggregator {

    final HttpClient client;
    final ObjectMapper mapper;
    private static final int MAX_BYTES = 10 * 1024 * 1024;

    protected AbstractAggregator() {
        this.client = HttpClientProvider.getClient();
        this.mapper = ObjectMapperProvider.getMapper();
    }

    protected List<CompletableFuture<RawResponse>> fetchJobs(List<URI> uris) {
        return uris.stream()
                .map(uri -> {
                    HttpRequest request = defaultRequest(uri);
                    return client.sendAsync(request, ofLimitedString())
                            .thenApply(response -> {
                                if (response.statusCode() == 200) {
                                    return mappingLogic(response.body());
                                } else throw new RuntimeException("Failed, response code:" + response.statusCode());
                            });
                }).toList();
    }

    protected abstract RawResponse mappingLogic(String responseBody);

    protected HttpRequest.Builder defaultRequestBuilder(URI uri) {
        return HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(10))
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                        "(KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");
    }

    private HttpRequest defaultRequest(URI uri) {
        return defaultRequestBuilder(uri)
                .header("Accept", "application/json")
                .GET()
                .build();
    }

    protected HttpResponse.BodyHandler<String> ofLimitedString() {
        return _ -> HttpResponse.BodySubscribers.mapping(
                HttpResponse.BodySubscribers.ofInputStream(),
                is -> {
                    try (is) {
                        byte[] data = is.readNBytes(MAX_BYTES + 1);
                        if (data.length > MAX_BYTES) {
                            throw new RuntimeException("Unlimit response length");
                        }
                        return new String(data, StandardCharsets.UTF_8);
                    } catch (IOException e) {
                        throw new RuntimeException("Cannot read current body", e);
                    }
                }
        );
    }

    protected LocalDateTime parseDate(String date, Long epoch) {
        if (!date.isBlank()) {
            try {
                return OffsetDateTime.parse(date).toLocalDateTime();
            } catch (DateTimeParseException ignored) {}
        }
        if (epoch != null && epoch > 0) {
            return LocalDateTime.ofInstant(Instant.ofEpochSecond(epoch), ZoneOffset.UTC);
        }
        return LocalDateTime.of(1970, Month.NOVEMBER, 30, 0, 0, 0);
    }
}
