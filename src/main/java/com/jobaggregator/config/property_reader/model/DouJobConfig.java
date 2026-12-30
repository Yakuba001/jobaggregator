package com.jobaggregator.config.property_reader.model;

import com.jobaggregator.config.property_reader.AppConfig;

import java.util.Properties;

public record DouJobConfig(
        String url,
        int handshakeTimeout
) {

    public static DouJobConfig from(Properties properties) {
        String baseUrl = AppConfig.getString(
                properties,
                "https://jobs.dou.ua/vacancies/feeds/",
                "dou.provider.url");
        int handShakeTimeout = AppConfig.getPositiveInteger(
                properties,
                10,
                "dou.provider.handshake.timeout");
        return new DouJobConfig(baseUrl, handShakeTimeout);
    }
}
