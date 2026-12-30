package com.jobaggregator.service;

import com.jobaggregator.client.model.SearchQuery;
import com.jobaggregator.client.provider.JobOfferProvider;
import com.jobaggregator.config.property_reader.model.AggregationConfig;
import com.jobaggregator.model.JobOffer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeoutException;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class AggregationServiceTest {

    private JobOfferProvider provider;
    private AggregationService service;

    private final SearchQuery testQuery = new SearchQuery(List.of("Java"), null);
    private final JobOffer testOffer = new JobOffer(
            "Remotive job provider",
            123L,
            "localhost",
            "Java developer",
            "Work from your imagination",
            "Remote",
            "2026");

    @BeforeEach
    void setUp() {
        provider = mock(JobOfferProvider.class);
        service = new AggregationService(
                Executors.newVirtualThreadPerTaskExecutor(),
                List.of(provider),
                new AggregationConfig(99));
    }

    @Test
    void fetchJobOffers_shouldReturnFetchedJobs_whenProviderReturnSomething() {
        when(provider.fetchJobs(testQuery)).thenReturn(List.of(testOffer));

        List<JobOffer> resultList = service.fetchJobOffers(new SearchQuery(List.of("Java"), null));

        assertThat(resultList).hasSize(1);
        assertThat(resultList.getFirst()).isEqualTo(testOffer);
    }

    @Test
    void fetchJobOffers_shouldReturnEmptyList_whenProviderThrowException() {
        when(provider.fetchJobs(testQuery)).thenThrow(new RuntimeException());

        List<JobOffer> resultList = service.fetchJobOffers(new SearchQuery(List.of("Java"), null));

        assertThat(resultList).isEmpty();
    }

    @Test
    void fetchJobOffers_shouldReturnFetchedJobs_whenOneProviderThrowExceptionButTheOtherNot() {
        JobOfferProvider secondProvider = mock(JobOfferProvider.class);
        AggregationService testService = new AggregationService(
                Executors.newVirtualThreadPerTaskExecutor(),
                List.of(provider, secondProvider),
                new AggregationConfig(100));
        when(provider.fetchJobs(testQuery)).thenThrow(new RuntimeException());
        when(secondProvider.fetchJobs(testQuery)).thenReturn(List.of(testOffer));

        List<JobOffer> resultList = testService.fetchJobOffers(new SearchQuery(List.of("Java"), null));

        assertThat(resultList).hasSize(1);
    }

    @Test
    void fetchJobOffers_shouldReturnEmptyList_whenTimeoutOccurs() {
        when(provider.fetchJobs(testQuery)).thenThrow(new CompletionException(new TimeoutException("Timeout")));

        List<JobOffer> resultList = service.fetchJobOffers(new SearchQuery(List.of("Java"), null));

        assertThat(resultList).isEmpty();
    }

    @Test
    void fetchJobOffers_shouldReturnFilteredJobs_whenProviderReturnSomething() {
        JobOffer nonFilteredOffer = new JobOffer(
                "Remotive job provider",
                1L,
                "localhost",
                "Python",
                "Unnecessary language",
                "Remote",
                "2026");
        when(provider.fetchJobs(testQuery)).thenReturn(List.of(testOffer, nonFilteredOffer));

        List<JobOffer> resultList = service.fetchJobOffers(new SearchQuery(List.of("Java"), null));

        assertThat(resultList).hasSize(1);
        assertThat(resultList.getFirst()).isEqualTo(testOffer);
    }

    @ParameterizedTest
    @MethodSource("provideSearchQuery")
    void fetchJobOffers_shouldReturnEmptyList_whenQueryIsInvalid(SearchQuery query) {
        List<JobOffer> result = service.fetchJobOffers(query);

        assertThat(result).isEmpty();
    }

    private static Stream<SearchQuery> provideSearchQuery() {
        return Stream.of(
                null,
                new SearchQuery(null, null),
                new SearchQuery(List.of(), null),
                new SearchQuery(Arrays.asList(" ", null), null));
    }
}
