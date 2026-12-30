package com.jobaggregator.service;

import com.jobaggregator.client.model.SearchQuery;
import com.jobaggregator.config.property_reader.model.CacheConfig;
import com.jobaggregator.model.JobOffer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CachedAggregationServiceTest {

    private JobAggregatorService rawService;
    private CachedAggregationService service;

    private final List<JobOffer> expectedList = List.of(new JobOffer(
            "Remotive job provider",
            123L,
            "https://remotive.com",
            "Java Developer",
            "Test description",
            "Remote",
            "2026-12-22"));
    private final SearchQuery testQuery = new SearchQuery(List.of("Java Developer", "Python Developer"), null);

    @BeforeEach
    void setUp() {
        rawService = Mockito.mock(AggregationService.class);
        CacheConfig config = new CacheConfig(1, 1);
        service = new CachedAggregationService(rawService, config);
    }

    @Test
    void fetchJobOffers_shouldFetchJobOffersOnce_whenRequestTheSame() {
        when(rawService.fetchJobOffers(testQuery)).thenReturn(expectedList);

        List<JobOffer> resultList = service.fetchJobOffers(testQuery);
        List<JobOffer> cachedList = service.fetchJobOffers(testQuery);

        assertThat(resultList).isEqualTo(expectedList);
        assertThat(cachedList).isEqualTo(expectedList);

        verify(rawService).fetchJobOffers(testQuery);
    }

    @Test
    void fetchJobOffers_shouldFilterCachedOffersByLocation_withoutCallingDelegateAgain() {
        JobOffer remoteOffer = new JobOffer(
                "Provider",
                1L,
                "https://a.com",
                "Java Developer",
                "Desc",
                "Віддалено",
                "2026-12-22");
        JobOffer kyivOffer = new JobOffer(
                "Provider",
                2L,
                "https://b.com",
                "Java Developer",
                "Desc",
                "Київ",
                "2026-12-22");
        JobOffer usaOffer = new JobOffer(
                "Provider",
                3L,
                "https://c.com",
                "Java Developer",
                "Desc",
                "USA",
                "2026-12-22");
        when(rawService.fetchJobOffers(new SearchQuery(List.of("Java Developer"), null)))
                .thenReturn(List.of(remoteOffer, kyivOffer, usaOffer));
        List<JobOffer> ukraineResult =
                service.fetchJobOffers(new SearchQuery(List.of("Java Developer"), "ukraine"));
        List<JobOffer> remoteResult =
                service.fetchJobOffers(new SearchQuery(List.of("Java Developer"), "remote"));

        assertThat(ukraineResult).containsExactly(kyivOffer);
        assertThat(remoteResult).containsExactly(remoteOffer);

        verify(rawService, times(1)).fetchJobOffers(any());
    }

    @ParameterizedTest
    @MethodSource("invalidQueries")
    void fetchJobOffers_shouldReturnEmptyListAndAvoidEngageWithDelegate_whenQueryInvalid(SearchQuery query) {
        List<JobOffer> resultList = service.fetchJobOffers(query);

        assertThat(resultList).isEmpty();
        verifyNoInteractions(rawService);
    }

    private static Stream<SearchQuery> invalidQueries() {
        return Stream.of(
                null,
                new SearchQuery(null, null),
                new SearchQuery(List.of(), null));
    }
}
