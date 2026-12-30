package com.jobaggregator.config.property_reader.model;

import com.jobaggregator.config.property_reader.AppConfig;

import java.util.Properties;

public record AggregationConfig(
        int timeout
) {

    public static AggregationConfig from(Properties properties) {
        int timeout = AppConfig.getPositiveInteger(properties, 10000, "aggregation.service.timeout");
        return new AggregationConfig(timeout);
    }
}
