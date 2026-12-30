package com.jobaggregator.client.provider.remotive;

import com.jobaggregator.client.model.SearchQuery;
import com.jobaggregator.client.provider.AbstractMockServer;
import com.jobaggregator.client.provider.RemotiveJobProvider;
import com.jobaggregator.config.property_reader.model.RemotiveJobConfig;
import com.jobaggregator.model.JobOffer;
import mockwebserver3.MockResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

public class RemotiveJobProviderIT extends AbstractMockServer {

    private RemotiveJobProvider provider;

    @BeforeEach
    public void setUp() throws IOException {
        server.start();
        String providedUrl = server.url("/api/remote-jobs").toString();
        provider = new RemotiveJobProvider(new RemotiveJobConfig(providedUrl, 1));
    }

    @Test
    void fetchJobs_shouldReturnCorrectJobOfferList_whenRequestAndResponseIsCorrect() {
        stubRemotiveResponse(123, "Java Developer", 200);
        stubRemotiveResponse(1234, "Python Developer", 200);
        List<JobOffer> expectedList = List.of(
                getExpectedOffer(
                        "Remotive job provider",
                        123L,
                        "https://remotive.com",
                        "Java Developer"),
                getExpectedOffer(
                        "Remotive job provider",
                        1234L, "https://remotive.com",
                        "Python Developer"));

        List<JobOffer> resultList =
                provider.fetchJobs(new SearchQuery(List.of(" Java Developer", "Python Developer"), null));

        assertThat(resultList).hasSize(2);
        assertThat(resultList).containsExactlyInAnyOrderElementsOf(expectedList);
    }

    @Test
    void fetchJobs_shouldCorrectlyHandleDiffStatusCodes_whenOneResultIs200ButTheOtherIsDiff() {
        stubRemotiveResponse(123, "Java Developer", 200);
        stubRemotiveResponse(1234, "Python Developer", 500);
        List<JobOffer> expectedList = List.of(
                getExpectedOffer(
                        "Remotive job provider",
                        123L,
                        "https://remotive.com",
                        "Java Developer"));

        List<JobOffer> resultList =
                provider.fetchJobs(new SearchQuery(List.of(" Java Developer", "Python Developer"), null));

        assertThat(resultList).hasSize(1);
        assertThat(resultList).containsExactlyInAnyOrderElementsOf(expectedList);
    }

    @Test
    void fetchJobs_shouldReturnEmptyList_whenTimeoutExceeded() {
        server.enqueue(new MockResponse.Builder()
                .headersDelay(2, TimeUnit.SECONDS)
                .build());

        List<JobOffer> resultList =
                provider.fetchJobs(new SearchQuery(List.of(" Java Developer"), null));

        assertThat(resultList).isEmpty();
    }
}
