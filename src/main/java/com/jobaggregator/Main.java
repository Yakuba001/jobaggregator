package com.jobaggregator;

import com.jobaggregator.client.provider.DouJobProvider;
import com.jobaggregator.client.provider.JobOfferProvider;
import com.jobaggregator.client.provider.RemotiveJobProvider;
import com.jobaggregator.config.property_reader.AppConfig;
import com.jobaggregator.config.property_reader.model.*;
import com.jobaggregator.frontend.WebRunner;
import com.jobaggregator.service.AggregationService;
import com.jobaggregator.service.CachedAggregationService;
import com.jobaggregator.service.JobAggregatorService;
import com.sun.net.httpserver.HttpServer;

import java.util.List;
import java.util.Properties;
import java.util.concurrent.Executors;

public final class Main {

    static void main() {
        WebRunner webRunner = getWebRunner();
        int port = Integer.parseInt(System.getenv().getOrDefault("SERVER_PORT", "0"));
        HttpServer server = webRunner.start(port);
        webRunner.browseInvoke(server.getAddress().getPort());
    }

    private static List<JobOfferProvider> getProviders(Properties properties) {
        return List.of(
                new RemotiveJobProvider(RemotiveJobConfig.from(properties)),
                new DouJobProvider(DouJobConfig.from(properties)));
    }

    private static JobAggregatorService getCachedService(Properties properties) {
        JobAggregatorService rawService = new AggregationService(
                Executors.newVirtualThreadPerTaskExecutor(),
                getProviders(properties),
                AggregationConfig.from(properties));
        return new CachedAggregationService(rawService, CacheConfig.from(properties));
    }

    private static WebRunner getWebRunner() {
        Properties properties = AppConfig.loadProperty("config.properties");
        return new WebRunner(ServerConfig.from(properties), getCachedService(properties), () -> System.exit(0));
    }
}
