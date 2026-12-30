package com.jobaggregator.model;

import org.jsoup.Jsoup;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public record JobOffer(
        String source,
        Long id,
        String url,
        String title,
        String description,
        String location,
        String publishedAt
) {

    private static final DateTimeFormatter UNIFIED_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final List<DateTimeFormatter> PARSERS = List.of(
            DateTimeFormatter.ISO_DATE_TIME,
            DateTimeFormatter.RFC_1123_DATE_TIME,
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"),
            DateTimeFormatter.ofPattern("dd.MM.yyyy"),
            DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("uk")),
            DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("ru")),
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    );

    public JobOffer {
        description = cleanHtml(description);
        publishedAt = normalizeDate(publishedAt);
    }

    private static String cleanHtml(String html) {
        if (html == null || html.isBlank()) {
            return "";
        }
        return Jsoup.parse(html).text();
    }

    private static String normalizeDate(String rawDate) {
        if (rawDate == null || rawDate.isBlank()) {
            return "N/A";
        }
        String trimmed = rawDate.trim();
        String lower = trimmed.toLowerCase();
        if (lower.contains("сьогодні") || lower.contains("сегодня") || lower.contains("today")) {
            return LocalDateTime.now().format(UNIFIED_FORMAT);
        }
        if (lower.contains("вчора") || lower.contains("вчера") || lower.contains("yesterday")) {
            return LocalDateTime.now().minusDays(1).format(UNIFIED_FORMAT);
        }
        for (DateTimeFormatter formatter : PARSERS) {
            try {
                ZonedDateTime zdt = ZonedDateTime.parse(trimmed, formatter);
                return zdt.withZoneSameInstant(ZoneId.systemDefault()).format(UNIFIED_FORMAT);
            } catch (DateTimeParseException ignored) {}
            try {
                LocalDateTime ldt = LocalDateTime.parse(trimmed, formatter);
                return ldt.format(UNIFIED_FORMAT);
            } catch (DateTimeParseException ignored) {}
            try {
                LocalDate ld = LocalDate.parse(trimmed, formatter);
                return ld.atStartOfDay().format(UNIFIED_FORMAT);
            } catch (DateTimeParseException ignored) {}
        }
        return trimmed;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || o.getClass() != this.getClass()) return false;
        JobOffer that = (JobOffer) o;
        return Objects.equals(this.id, that.id)
                && Objects.equals(this.url, that.url)
                && Objects.equals(this.source, that.source);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id, this.url, this.source);
    }
}
