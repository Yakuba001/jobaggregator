package com.jobaggregator.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import static org.assertj.core.api.Assertions.assertThat;

public class JobOfferTest {

    @ParameterizedTest
    @CsvSource({
            "'2026-12-28 16:53:10', '2026-12-28 16:53'",
            "'2026-12-28 16:53', '2026-12-28 16:53'",
            "'2026-12-28', '2026-12-28 00:00'",
            "'28.12.2026 09:30', '2026-12-28 09:30'",
            "'28.12.2026', '2026-12-28 00:00'",
            "'28 грудня 2026', '2026-12-28 00:00'",
            "'28 декабря 2026', '2026-12-28 00:00'",
            "'28 Dec 2026', '2026-12-28 00:00'"
    })
    void constructor_shouldNormalizeDifferentDateFormats(String rawDate, String expectedDate) {
        JobOffer offer = createOfferWithDate(rawDate);
        assertThat(offer.publishedAt()).isEqualTo(expectedDate);
    }

    @Test
    void constructor_shouldNormalizeIsoAndRfcDates() {
        JobOffer isoOffer = createOfferWithDate("2026-12-28T14:20:00Z");
        JobOffer rfcOffer = createOfferWithDate("Mon, 28 Dec 2026 14:20:00 GMT");

        assertThat(isoOffer.publishedAt()).matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}");
        assertThat(rfcOffer.publishedAt()).matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}");
    }

    @ParameterizedTest
    @ValueSource(strings = {"сьогодні", "Сегодня", "today"})
    void constructor_shouldNormalizeTodayKeyword(String todayWord) {
        String expectedPrefix = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        JobOffer offer = createOfferWithDate(todayWord);

        assertThat(offer.publishedAt()).startsWith(expectedPrefix);
    }

    @ParameterizedTest
    @ValueSource(strings = {"вчора", "Вчера", "yesterday"})
    void constructor_shouldNormalizeYesterdayKeyword(String yesterdayWord) {
        String expectedPrefix = LocalDate.now().minusDays(1)
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        JobOffer offer = createOfferWithDate(yesterdayWord);

        assertThat(offer.publishedAt()).startsWith(expectedPrefix);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void constructor_shouldReturnEmptyString_whenDateIsNullOrBlank(String invalidDate) {
        JobOffer offer = createOfferWithDate(invalidDate);
        assertThat(offer.publishedAt()).isEqualTo("N/A");
    }

    @Test
    void constructor_shouldReturnRawTrimmedString_whenDateFormatIsUnknown() {
        JobOffer offer = createOfferWithDate("  Unknown format  ");
        assertThat(offer.publishedAt()).isEqualTo("Unknown format");
    }

    @Test
    void constructor_shouldCleanHtmlFromDescription() {
        JobOffer offer = new JobOffer(
                "Source", 1L, "https://example.com", "Java Dev",
                "<p>Hello <b>World</b>!<br>New line</p>", "Remote", "2026-12-28"
        );
        assertThat(offer.description()).isEqualTo("Hello World! New line");
    }

    @Test
    void equalsAndHashCode_shouldCompareByIdAndUrlOnly() {
        JobOffer offer1 = new JobOffer(
                "Src1",
                100L,
                "https://job.com",
                "Java",
                "Desc 1",
                "Kyiv",
                "2026-12-28");
        JobOffer offer2 = new JobOffer(
                "Src1",
                100L,
                "https://job.com",
                "Python",
                "Desc 2",
                "Lviv",
                "2026-12-29");
        JobOffer offer3 = new JobOffer(
                "Src1",
                200L,
                "https://job.com",
                "Java", "Desc 1",
                "Kyiv",
                "2026-12-28");

        assertThat(offer1).isEqualTo(offer1);
        assertThat(offer1).hasSameHashCodeAs(offer2);
        assertThat(offer1).isNotEqualTo(offer3);
    }

    private JobOffer createOfferWithDate(String date) {
        return new JobOffer(
                "TestSource",
                1L,
                "https://example.com",
                "Title",
                "Desc",
                "Remote",
                date);
    }
}
