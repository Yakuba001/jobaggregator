package com.jobaggregator.config.property_reader.model;

import com.jobaggregator.config.property_reader.AppConfig;

import java.util.Properties;

public record RemotiveJobConfig(
        String url,
        int handshakeTimeout
) {

    public static RemotiveJobConfig from(Properties properties) {
        String baseUrl = AppConfig.getString(
                properties,
                "https://remotive.com/api/remote-jobs",
                "remotive.provider.url");
        int handShakeTimeout = AppConfig.getPositiveInteger(
                properties,
                10,
                "remotive.provider.handshake.timeout");
        return new RemotiveJobConfig(baseUrl, handShakeTimeout);
    }
}
