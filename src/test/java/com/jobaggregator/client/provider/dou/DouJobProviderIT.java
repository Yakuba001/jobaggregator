package com.jobaggregator.client.provider.dou;

import com.jobaggregator.client.model.SearchQuery;
import com.jobaggregator.client.provider.AbstractMockServer;
import com.jobaggregator.client.provider.DouJobProvider;
import com.jobaggregator.config.property_reader.model.DouJobConfig;
import com.jobaggregator.model.JobOffer;
import mockwebserver3.MockResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

public class DouJobProviderIT extends AbstractMockServer {

    private static final String JAVA_LINK = "https://dou.ua" + "/vacancies/123/";
    private static final String PYTHON_LINK = "https://dou.ua" + "/vacancies/1234/";
    private DouJobProvider provider;

    @BeforeEach
    void setUp() {
        String providedUrl = server.url("/vacancies/feeds/").toString();
        provider = new DouJobProvider(new DouJobConfig(providedUrl, 1));
    }

    @Test
    void fetchJobs_shouldReturnCorrectJobOfferList_whenRequestAndResponseIsCorrect() {
        stubDouResponse("Java developer", JAVA_LINK, 200);
        stubDouResponse("Python developer", PYTHON_LINK, 200);
        List<JobOffer> expectedList = List.of(
                getExpectedOffer("DOU job provider", 123L, JAVA_LINK, "Java Developer"),
                getExpectedOffer("DOU job provider", 1234L, PYTHON_LINK, "Python Developer"));

        List<JobOffer> resultList =
                provider.fetchJobs(new SearchQuery(List.of("Java Developer", "Python Developer"), null));

        assertThat(resultList).hasSize(2);
        assertThat(resultList).containsExactlyInAnyOrderElementsOf(expectedList);
    }

    @Test
    void fetchJobs_shouldCorrectlyHandleDiffStatusCodes_whenOneResultIs200ButTheOtherIsDiff() {
        stubDouResponse("Java developer", JAVA_LINK, 200);
        stubDouResponse("Python developer", PYTHON_LINK, 500);
        List<JobOffer> expectedList = List.of(
                getExpectedOffer("DOU job provider", 123L, JAVA_LINK, "Java Developer"));

        List<JobOffer> resultList =
                provider.fetchJobs(new SearchQuery(List.of("Java Developer", "Python Developer"), null));

        assertThat(resultList).hasSize(1);
        assertThat(resultList).containsExactlyInAnyOrderElementsOf(expectedList);
    }

    @Test
    void fetchJobs_shouldReturnEmptyList_whenTimeoutExceeded() {
        server.enqueue(new MockResponse.Builder()
                .headersDelay(2, TimeUnit.SECONDS)
                .build());

        List<JobOffer> resultList = provider.fetchJobs(new SearchQuery(List.of("Java Developer"), null));

        assertThat(resultList).isEmpty();
    }
}
