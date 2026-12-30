package com.jobaggregator.client.provider.remotive;

import com.jobaggregator.client.provider.AbstractTestConfig;
import com.jobaggregator.client.provider.RemotiveJobProvider;
import com.jobaggregator.config.mapper.ObjectMapperProvider;
import com.jobaggregator.config.property_reader.model.RemotiveJobConfig;
import com.jobaggregator.model.JobOffer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;

import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class RemotiveJobProviderTest extends AbstractTestConfig {

    @BeforeEach
    void setup() {
        jobProvider = new RemotiveJobProvider(
                client,
                ObjectMapperProvider.getJsonMapper(),
                "JSON",
                new RemotiveJobConfig(remotiveUrl, testHandshakeTimeout));
    }

    @Test
    void fetchJobs_shouldReturnCorrectURI_whenQueryIsValid() {
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn(getJsonMockResponse(remotiveUrl));
        when(client.sendAsync(any(HttpRequest.class), ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()))
                .thenReturn(CompletableFuture.completedFuture(response));

        List<JobOffer> result = jobProvider.fetchJobs(testQuery);

        ArgumentCaptor<HttpRequest> captor = ArgumentCaptor.forClass(HttpRequest.class);
        verify(client).sendAsync(captor.capture(), any());

        HttpRequest request = captor.getValue();
        String requestUri = request.uri().toString();
        String requestMethod = request.method();
        String requestHeader = request.headers().firstValue("Accept").orElse(null);
        Duration handshakeTimeout = request.timeout().orElse(null);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst()).isEqualTo(getExpectedOffer("Remotive job provider", remotiveUrl));
        assertThat(requestUri).isEqualTo(remotiveUrl + "?search=Java+Developer");
        assertThat(requestMethod).isEqualTo("GET");
        assertThat(requestHeader).isEqualTo("application/json");
        assertThat(handshakeTimeout).isEqualTo(Duration.ofSeconds(testHandshakeTimeout));
    }
}
