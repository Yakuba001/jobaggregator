package com.jobaggregator.config.http;

import com.jobaggregator.config.property_reader.AppConfig;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class HttpClientProvider {

    private static final HttpClient CLIENT;
    private static final ExecutorService EXECUTOR;

    static {
        int timeout = AppConfig.getPositiveInteger(
                AppConfig.loadProperty("config.properties"), 10, "http.connect.timeout");
        EXECUTOR = Executors.newVirtualThreadPerTaskExecutor();
        CLIENT = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(timeout))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .executor(EXECUTOR)
                .build();
        Runtime.getRuntime().addShutdownHook(new Thread(HttpClientProvider::close));
    }

    private HttpClientProvider() {
        throw new UnsupportedOperationException("Utility class");
    }

    public static HttpClient getClient() {
        return CLIENT;
    }

    private static void close() {
        CLIENT.close();
        EXECUTOR.close();
    }
}
