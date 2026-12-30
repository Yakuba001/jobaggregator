package com.jobaggregator.client.provider.dou;

import com.jobaggregator.client.provider.AbstractTestConfig;
import com.jobaggregator.client.provider.DouJobProvider;
import com.jobaggregator.config.mapper.ObjectMapperProvider;
import com.jobaggregator.config.property_reader.model.DouJobConfig;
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

public class DouJobProviderTest extends AbstractTestConfig {

    @BeforeEach
    void setup() {
        jobProvider = new DouJobProvider(
                client,
                ObjectMapperProvider.getXmlMapper(),
                "XML",
                new DouJobConfig(douUrl, testHandshakeTimeout));
    }

    @Test
    void fetchJobs_shouldReturnCorrectURI_whenQueryIsValid() {
        when(response.statusCode()).thenReturn(200);

        when(response.body()).thenReturn(getXmlMockResponse(douUrl));

        when(client.sendAsync(any(HttpRequest.class), ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()))
                .thenReturn(CompletableFuture.completedFuture(response));

        List<JobOffer> result = jobProvider.fetchJobs(testQuery);

        ArgumentCaptor<HttpRequest> captor = ArgumentCaptor.forClass(HttpRequest.class);
        verify(client).sendAsync(captor.capture(), any());

        HttpRequest request = captor.getValue();
        String requestUri = request.uri().toString();
        String requestMethod = request.method();
        String acceptTypeHeader = request.headers().firstValue("Accept").orElse(null);
        String userAgentHeader = request.headers().firstValue("User-Agent").orElse(null);

        Duration handshakeTimeout = request.timeout().orElse(null);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst())
                .isEqualTo(getExpectedOffer("DOU job provider", douUrl + "/vacancies/123/"));
        assertThat(requestUri).isEqualTo(douUrl + "?category=Java+Developer");
        assertThat(requestMethod).isEqualTo("GET");
        assertThat(acceptTypeHeader).isEqualTo("application/xml");
        assertThat(userAgentHeader).isEqualTo(USER_AGENT_TEMPLATE);
        assertThat(handshakeTimeout).isEqualTo(Duration.ofSeconds(testHandshakeTimeout));
    }
}
