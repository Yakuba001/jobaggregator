package com.jobaggregator.frontend;

import com.jobaggregator.client.model.SearchQuery;
import com.jobaggregator.config.property_reader.model.ServerConfig;
import com.jobaggregator.model.JobOffer;
import com.jobaggregator.service.JobAggregatorService;
import com.sun.net.httpserver.HttpServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.*;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

public final class WebRunner {

    private static final Logger log = LoggerFactory.getLogger(WebRunner.class);
    private final ServerConfig config;
    private final JobAggregatorService service;
    private final String mainTemplate;
    private final String shutdownTemplate;
    private final Runnable onShutdown;

    public WebRunner(ServerConfig serverConfig, JobAggregatorService service, Runnable onShutdown) {
        this.config = serverConfig;
        this.service = service;
        this.mainTemplate = loadTemplate(serverConfig.mainPath());
        this.shutdownTemplate = loadTemplate(serverConfig.shutdownPath());
        this.onShutdown = onShutdown;
    }

    public HttpServer start(int port) {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
            server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
            port = server.getAddress().getPort();
            mainContext(server, service);
            shutdownContext(server);
            server.start();
            log.info("Server started, listening on port {}", port);
            return server;
        } catch (IOException e) {
            log.warn("Failed to start server on port: {}", port, e);
            throw new IllegalStateException("Failed to start server on port: " + port, e);
        }
    }

    private void mainContext(HttpServer server, JobAggregatorService service) {
        server.createContext("/", exchange -> {
            if (!"/".equals(exchange.getRequestURI().getPath())) {
                exchange.sendResponseHeaders(404, -1);
                exchange.close();
                return;
            }
            String rawQuery = exchange.getRequestURI().getRawQuery();
            String input = extractQueryParam(rawQuery, "q");
            String location = extractQueryParam(rawQuery, "location").trim();
            List<String> positions = Arrays.stream(input.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isBlank())
                    .toList();
            String cleanQuery = String.join(", ", positions);
            if (!input.equals(cleanQuery)) {
                String redirectUrl = cleanQuery.isEmpty()
                        ? "/"
                        : "/?q=" + URLEncoder.encode(cleanQuery, StandardCharsets.UTF_8)
                        + (location.isEmpty() ? "" : "&location="
                        + URLEncoder.encode(location, StandardCharsets.UTF_8));
                exchange.getResponseHeaders().set("Location", redirectUrl);
                exchange.sendResponseHeaders(302, -1);
                exchange.close();
                return;
            }
            List<JobOffer> offers = positions.isEmpty()
                    ? List.of()
                    : service.fetchJobOffers(new SearchQuery(positions, location.isEmpty() ? null : location));
            byte[] bytes = buildHtml(cleanQuery, location, offers).getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
    }

    private static String extractQueryParam(String rawQuery, String paramName) {
        if (rawQuery == null || rawQuery.isBlank()) {
            return "";
        }
        return Arrays.stream(rawQuery.split("&"))
                .map(pair -> pair.split("=", 2))
                .filter(kv -> kv.length == 2 && decodeSafe(kv[0]).equals(paramName))
                .map(kv -> decodeSafe(kv[1]))
                .filter(val -> !val.isEmpty())
                .collect(Collectors.joining(", "));
    }

    private static String decodeSafe(String value) {
        try {
            return URLDecoder.decode(value, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            log.warn("Invalid percent-encoding in query parameter: '{}'", value);
            return "";
        }
    }

    private String buildHtml(String query, String location, List<JobOffer> offers) {
        StringBuilder cards = new StringBuilder();
        for (JobOffer job : offers) {
            cards.append("""
                    <div class="card">
                        <h2><a href="%s" target="_blank">%s</a></h2>
                        <div class="meta">
                            <span>📍 %s</span>
                            <span>📅 %s</span>
                            <span>🌐 %s</span>
                        </div>
                        <p class="desc">%s</p>
                    </div>
                    """.formatted(
                    sanitizeUrl(job.url()),
                    escapeHtml(job.title()),
                    escapeHtml(job.location()),
                    escapeHtml(job.publishedAt()),
                    escapeHtml(job.source()),
                    escapeHtml(job.description())));
        }
        return mainTemplate
                .replace("{{QUERY}}", escapeHtml(query))
                .replace("{{LOCATION}}", escapeHtml(location))
                .replace("{{COUNT}}", String.valueOf(offers.size()))
                .replace("{{CARDS}}", cards.toString());
    }

    public void browseInvoke(int port) {
        String url = config.baseUrl() + port;
        if (Desktop.isDesktopSupported()) {
            try {
                Desktop.getDesktop().browse(URI.create(url));
            } catch (IOException e) {
                log.warn("Failed to browse to url: {}", url, e);
                throw new IllegalStateException("Failed to browse to url: " + url, e);
            }
        } else log.warn("Desktop is not supported");
    }

    private static String sanitizeUrl(String url) {
        if (url == null || url.isBlank()) {
            return "#";
        }
        try {
            URI uri = URI.create(url);
            String scheme = uri.getScheme();
            if ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme)) {
                return escapeHtml(uri.toString());
            }
        } catch (IllegalArgumentException _) {}
        return "#";
    }

    private void shutdownContext(HttpServer server) {
        server.createContext("/shutdown", exchange -> {
            byte[] bytes = shutdownTemplate.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
            log.info("Shutdown requested Web UI. Stopping server...");
            Thread.startVirtualThread(() -> {
               server.stop(0);
               onShutdown.run();
            });
        });
    }

    private static String loadTemplate(String path) {
        try (InputStream is = WebRunner.class.getResourceAsStream(path)) {
            if (is == null) {
                throw new IllegalStateException("Template not found in resources: " + path);
            }
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load template: " + path, e);
        }
    }

    private static String escapeHtml(String text) {
        if (text == null) return "N/A";
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
