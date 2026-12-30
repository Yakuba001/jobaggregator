package com.jobaggregator.config.property_reader.model;

import com.jobaggregator.config.property_reader.AppConfig;

import java.util.Properties;

public record ServerConfig(
        String baseUrl,
        String mainPath,
        String shutdownPath
) {

    public static ServerConfig from(Properties properties) {
        String baseUrl = AppConfig.getString(properties, "http://localhost:", "server.url");
        String templatePath = AppConfig.getString(properties, "/main.html", "web.path.main");
        String shutdownPath = AppConfig.getString(properties, "/shutdown.html", "web.path.shutdown");
        return new ServerConfig(baseUrl, templatePath, shutdownPath);
    }
}
