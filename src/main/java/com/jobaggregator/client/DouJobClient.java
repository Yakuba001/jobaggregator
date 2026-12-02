package com.jobaggregator.client;

import com.jobaggregator.model.remotive.RawResponse;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import tools.jackson.databind.JsonNode;

import java.net.CookieManager;
import java.net.HttpCookie;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;

public final class DouJobClient extends AbstractAggregator implements JobClient {

    private static final int MAX_DESCRIPTION_LENGTH = 300;
    private static final Map<String, Month> UKR_MONTHS = Map.ofEntries(
            Map.entry("січня", Month.JANUARY),
            Map.entry("лютого", Month.FEBRUARY),
            Map.entry("березня", Month.MARCH),
            Map.entry("квітня", Month.APRIL),
            Map.entry("травня", Month.MAY),
            Map.entry("червня", Month.JUNE),
            Map.entry("липня", Month.JULY),
            Map.entry("серпня", Month.AUGUST),
            Map.entry("вересня", Month.SEPTEMBER),
            Map.entry("жовтня", Month.OCTOBER),
            Map.entry("листопада", Month.NOVEMBER),
            Map.entry("грудня", Month.DECEMBER)
    );
    private final Duration requestDelay;

    public DouJobClient() {
        this(Duration.ofMillis(1500));
    }

    public DouJobClient(Duration requestDelay) {
        this.requestDelay = requestDelay;
    }

    @Override
    public boolean supports(String url) {
        return url != null && url.startsWith("https://jobs.dou.ua/vacancies/");
    }

    @Override
    public List<CompletableFuture<RawResponse>> fetchJobsJson(String url, List<String> params) {
        return params.stream()
                .map(category -> CompletableFuture.supplyAsync(
                        () -> fetchAllPages(url, category), client.executor().orElseThrow()))
                .toList();
    }

    @Override
    protected RawResponse mappingLogic(String responseBody) {
        List<RawResponse.Job> jobs = Jsoup.parse(responseBody)
                .select("li.l-vacancy").stream()
                .map(this::mapToJob)
                .filter(Objects::nonNull)
                .toList();
        return new RawResponse(jobs);
    }

    private void sleepWithJitter() {
        if (requestDelay == null || requestDelay.isZero() || requestDelay.isNegative()) return;
        try {
            long baseMillis = requestDelay.toMillis();
            long jitterMillis = ThreadLocalRandom.current()
                    .nextLong(baseMillis / 2, baseMillis + baseMillis / 2 + 1);
            Thread.sleep(jitterMillis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Dou scraping interrupted", e);
        }
    }

    private RawResponse fetchAllPages(String url, String category) {
        try {
            String encoded = URLEncoder.encode(category, StandardCharsets.UTF_8);
            String pageUrl = url + "?category=" + encoded;
            String xhrUrl = url + "xhr-load/?category=" + encoded;
            String firstHtml = sendGet(pageUrl);
            List<RawResponse.Job> allJobs = new ArrayList<>(mappingLogic(firstHtml).jobs());
            String csrfToken = extractCsrfTokenFromCookies(URI.create(pageUrl));
            if (csrfToken == null) {
                return new RawResponse(allJobs);
            }
            int count = 20;
            boolean isLast = false;
            while (!isLast) {
                sleepWithJitter();
                String jsonBody = sendXhrPost(xhrUrl, pageUrl, csrfToken, count);
                JsonNode root = mapper.readTree(jsonBody);
                String chunkHtml = root.path("html").asString();
                isLast = root.path("last").asBoolean(true);
                allJobs.addAll(mappingLogic(chunkHtml).jobs());
                count += 20;
            }
            return new RawResponse(allJobs);
        } catch (Exception e) {
            throw new RuntimeException("Failed to fetch dou jobs for: " + category, e);
        }
    }

    private String sendGet(String url) throws Exception {
        HttpRequest request = defaultRequestBuilder(URI.create(url))
                .header("Accept", "text/html")
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, ofLimitedString());
        if (response.statusCode() != 200) {
            throw new RuntimeException("Failed GET DOU page, status: " + response.statusCode());
        }
        return response.body();
    }

    private String sendXhrPost(String xhrUrl, String refererUrl, String csrfToken, int count) throws Exception {
        String formBody = "csrfmiddlewaretoken=" + csrfToken + "&count=" + count;
        HttpRequest request = defaultRequestBuilder(URI.create(xhrUrl))
                .header("Accept", "application/json")
                .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                .header("X-Requested-With", "XMLHttpRequest")
                .header("Referer", refererUrl)
                .POST(HttpRequest.BodyPublishers.ofString(formBody))
                .build();
        HttpResponse<String> response = client.send(request, ofLimitedString());
        if (response.statusCode() != 200) {
            throw new RuntimeException("Failed POST XHR DOU, status: " + response.statusCode());
        }
        return response.body();
    }

    private String extractCsrfTokenFromCookies(URI uri) {
        return client.cookieHandler()
                .filter(CookieManager.class::isInstance)
                .map(handler -> ((CookieManager) handler).getCookieStore().get(uri))
                .orElse(List.of()).stream()
                .filter(cookie -> "csrftoken".equals(cookie.getName()))
                .map(HttpCookie::getValue)
                .findFirst()
                .orElse(null);
    }

    private RawResponse.Job mapToJob(Element vacancy) {
        Element titleEl = vacancy.selectFirst("a.vt");
        if (titleEl == null) return null;
        return new RawResponse.Job(
                titleEl.attr("href"),
                titleEl.text(),
                parseDouDate(extractText(vacancy, "div.date", "")),
                extractText(vacancy, "span.cities", "Without location"),
                truncate(extractText(vacancy, "div.sh-info", ""))
        );
    }

    private LocalDateTime parseDouDate(String rawDate) {
        if (rawDate == null || rawDate.isBlank()) return parseDate("", 0L);
        try {
            String[] parts = rawDate.trim().split("\\s+");
            int day = Integer.parseInt(parts[0]);
            Month month = UKR_MONTHS.get(parts[1].toLowerCase());
            if (month == null) return parseDate("", 0L);
            LocalDate now = LocalDate.now();
            int year = now.getYear();
            if (now.getMonth() == Month.JANUARY && month == Month.DECEMBER) year--;
            return LocalDate.of(year, month, day).atStartOfDay();
        } catch (Exception e) {
            return parseDate("", 0L);
        }
    }

    private String extractText(Element parent, String cssQuery, String defaultValue) {
        Element el = parent.selectFirst(cssQuery);
        return el != null ? el.text() : defaultValue;
    }

    private String truncate(String text) {
        return text.length() <= MAX_DESCRIPTION_LENGTH ? text : text.substring(0, MAX_DESCRIPTION_LENGTH);
    }
}
