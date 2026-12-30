package com.jobaggregator.client.provider;

import com.jobaggregator.client.AbstractJobProvider;
import com.jobaggregator.client.model.SearchQuery;
import com.jobaggregator.config.http.HttpClientProvider;
import com.jobaggregator.config.mapper.ObjectMapperProvider;
import com.jobaggregator.config.property_reader.model.DouJobConfig;
import com.jobaggregator.model.JobOffer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DouJobProvider extends AbstractJobProvider {

    private final String baseUrl;
    private final int handshakeTimeout;
    private static final Pattern ID_PATTERN = Pattern.compile("/vacancies/(\\d+)/");
    private static final Pattern SALARY_SEGMENT =
            Pattern.compile(".*([$€₴\\d]|грн|usd|eur).*", Pattern.CASE_INSENSITIVE);
    private static final String UNKNOWN_LOCATION = "Unknown";

    public DouJobProvider(DouJobConfig config) {
        this(HttpClientProvider.getClient(), ObjectMapperProvider.getXmlMapper(), "XML", config);
    }

    public DouJobProvider(HttpClient client, ObjectMapper mapper, String formatName, DouJobConfig config) {
        super(client, mapper, formatName);
        this.baseUrl = config.url();
        this.handshakeTimeout = config.handshakeTimeout();
    }

    @Override
    protected List<HttpRequest> buildRequests(SearchQuery query) {
        return query.positions().stream()
                .filter(pos -> pos != null && !pos.isBlank())
                .map(pos -> {
                    URI uri =
                            URI.create(baseUrl + "?category=" + URLEncoder.encode(pos.trim(), StandardCharsets.UTF_8));
                    return HttpRequest.newBuilder()
                            .uri(uri)
                            .timeout(Duration.ofSeconds(handshakeTimeout))
                            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)" +
                                    " AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
                            .header("Accept", "application/xml")
                            .GET()
                            .build();
                })
                .toList();
    }

    @Override
    protected List<JobOffer> extractOffers(JsonNode root) {
        JsonNode items = root.path("channel").path("item");
        if (!items.isArray()) {
            if (items.isMissingNode() || items.isNull()) {
                return List.of();
            }
            items = mapper.createArrayNode().add(items);
        }
        List<JobOffer> jobs = new ArrayList<>();
        for (JsonNode job : items) {
            String link = job.path("link").asString();
            String title = job.path("title").asString();
            JobOffer offer = new JobOffer(
                    "DOU job provider",
                    extractId(link),
                    link,
                    title,
                    job.path("description").asString(),
                    extractLocation(title),
                    job.path("pubDate").asString());
            jobs.add(offer);
        }
        return jobs;
    }

    private long extractId(String link) {
        if (link == null) return 0L;
        Matcher matcher = ID_PATTERN.matcher(link);
        return matcher.find() ? Long.parseLong(matcher.group(1)) : 0L;
    }

    private String extractLocation(String title) {
        if (title == null || !title.contains(",")) {
            log.info("DOU title has no comma {}", title);
            return UNKNOWN_LOCATION;
        }
        String[] parts = title.split(",");
        List<String> locations = new ArrayList<>();
        for (int i = 1; i < parts.length; i++) {
            String segment = parts[i].trim();
            if (!segment.isEmpty() && !SALARY_SEGMENT.matcher(segment).matches()) {
                locations.add(segment);
            }
        }
        if (locations.isEmpty()) {
            log.info("Failed to extract location from DOU title: {}", title);
            return UNKNOWN_LOCATION;
        }
        return String.join(", ", locations);
    }
}
