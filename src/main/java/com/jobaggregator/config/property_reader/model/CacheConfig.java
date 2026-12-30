package com.jobaggregator.config.property_reader.model;

import com.jobaggregator.config.property_reader.AppConfig;

import java.util.Properties;

public record CacheConfig(
        int ttlMinutes,
        int maxSize
) {

    public static CacheConfig from(Properties properties) {
        int ttlMinutes = AppConfig.getPositiveInteger(properties, 10, "web.cache.ttl");
        int maxSize = AppConfig.getPositiveInteger(properties, 1000, "web.cache.size");
        return new CacheConfig(ttlMinutes, maxSize);
    }
}
