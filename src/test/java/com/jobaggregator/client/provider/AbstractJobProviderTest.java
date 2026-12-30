package com.jobaggregator.client.provider;

import com.jobaggregator.config.mapper.ObjectMapperProvider;
import com.jobaggregator.config.property_reader.model.RemotiveJobConfig;
import com.jobaggregator.model.JobOffer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;

import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

public class AbstractJobProviderTest extends AbstractTestConfig {

    @BeforeEach
    void setup() {
        jobProvider = new RemotiveJobProvider(
                client,
                ObjectMapperProvider.getJsonMapper(),
                "JSON",
                new RemotiveJobConfig(remotiveUrl, 1));
    }

    @Test
    void fetchJobs_shouldReturnListJobOffers_whenResponseCode200CorrectJsonWithoutExceptionsDuringTheFetch() {
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn(getJsonMockResponse(remotiveUrl));
        when(client.sendAsync(any(HttpRequest.class), ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()))
                .thenReturn(CompletableFuture.completedFuture(response));

        List<JobOffer> result = jobProvider.fetchJobs(testQuery);

        assertThat(result).hasSize(1);
    }

    @Test
    void fetchJobs_shouldReturnEmptyList_whenResponseCodeIsNot200() {
        when(response.statusCode()).thenReturn(500);
        when(client.sendAsync(any(HttpRequest.class), ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()))
                .thenReturn(CompletableFuture.completedFuture(response));

        List<JobOffer> result = jobProvider.fetchJobs(testQuery);

        assertThat(result).isEmpty();
    }

    @Test
    void fetchJobs_shouldReturnEmptyList_whenThrowJacksonExceptionDuringTheFetch() {
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("Non a json/xml response");
        when(client.sendAsync(any(HttpRequest.class), ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()))
                .thenReturn(CompletableFuture.completedFuture(response));

        List<JobOffer> result = jobProvider.fetchJobs(testQuery);

        assertThat(result).isEmpty();
    }
}
