package com.jobaggregator.config.property_reader;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.function.Function;

public class AppConfig {

    private static final Logger log = LoggerFactory.getLogger(AppConfig.class);

    private AppConfig() {
        throw new IllegalStateException("Utility class");
    }

    public static Properties loadProperty(String path) {
        Properties properties = new Properties();
        InputStream is = AppConfig.class.getClassLoader().getResourceAsStream(path);
        if (is == null) {
            log.warn("Cannot find properties file: {}", path);
            return properties;
        }
        try (InputStreamReader isr = new InputStreamReader(is, StandardCharsets.UTF_8)) {
            properties.load(isr);
        } catch (IOException e) {
            log.warn("Cannot load properties file: {}", path, e);
        }
        return properties;
    }

    public static int getPositiveInteger(Properties properties, int defaultValue, String address) {
        return valueResolve(properties, defaultValue, address, AppConfig::parsePositiveInt);
    }

    public static String getString(Properties properties, String defaultValue, String address) {
        return valueResolve(properties, defaultValue, address, AppConfig::parseString);
    }

    private static <T> T valueResolve(Properties properties,
                                      T defaultValue,
                                      String address,
                                      Function<String, T> parser) {
        String raw = properties.getProperty(address);
        if (raw == null || raw.isBlank()) {
            log.warn("Row in properties file is empty or blank, using default value:{}", defaultValue);
            return defaultValue;
        }
        T parsed = parser.apply(raw);
        return parsed != null ? parsed : defaultValue;
    }

    private static Integer parsePositiveInt(String rawValue) {
        try {
            int value = Integer.parseInt(rawValue.trim());
            if (value <= 0) {
                log.warn("Zero or negative value:{}", value);
                return null;
            }
            return value;
        } catch (NumberFormatException e) {
            log.warn("Cannot parse int from value:{}", rawValue);
            return null;
        }
    }

    private static String parseString(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            log.warn("Empty or blank value:{}", rawValue);
            return null;
        }
        return rawValue.trim();
    }
}
