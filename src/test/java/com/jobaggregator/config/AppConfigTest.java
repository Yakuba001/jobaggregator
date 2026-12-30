package com.jobaggregator.config;

import com.jobaggregator.config.property_reader.AppConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

public class AppConfigTest {

    private static final String TEST_PATH = "config.properties";

    @Test
    void loadProperty_shouldReturnNonEmptyProperty_whenFileExistsAndLoaded() {
        Properties props = AppConfig.loadProperty(TEST_PATH);

        boolean result = props.isEmpty();

        assertThat(result).isFalse();
    }

    @Test
    void loadProperty_shouldReturnEmptyProperty_whenFileDoesNotExist() {
        Properties props = AppConfig.loadProperty("invalid");

        boolean result = props.isEmpty();

        assertThat(result).isTrue();
    }

    @Test
    void getPositiveInteger_shouldReturnCorrectValue_whenPropertyValidAndExists() {
        Properties props = new Properties();
        props.setProperty("test", "  10 ");

        int result = AppConfig.getPositiveInteger(props, 30, "test");

        assertThat(result).isEqualTo(10);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "0 1", "0", "-1", "abc", "0.001"})
    void getPositiveInteger_shouldReturnDefault_whenInputInvalidValue(String value) {
        Properties props = new Properties();
        props.setProperty("test", value);
        int defaultTimeout = 30;

        int result = AppConfig.getPositiveInteger(props, defaultTimeout, "test");

        assertThat(result).isEqualTo(defaultTimeout);
    }

    @Test
    void getPositiveInteger_shouldReturnDefault_whenAddressDoesNotExists() {
        Properties props = new Properties();
        int defaultTimeout = 30;

        int result = AppConfig.getPositiveInteger(props, defaultTimeout, "test");

        assertThat(result).isEqualTo(defaultTimeout);
    }

    @Test
    void getString_shouldReturnString_whenPropertyValidAndExists() {
        Properties props = new Properties();
        props.setProperty("test", " hello  ");

        String result = AppConfig.getString(props, "test", "test");

        assertThat(result).isEqualTo("hello");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " "})
    void getString_shouldReturnDefault_whenPropertyContainsInvalidAmount(String value) {
        Properties props = new Properties();
        props.setProperty("test", value);
        String defaultValue = "Hello";

        String result = AppConfig.getString(props, defaultValue, "test");

        assertThat(result).isEqualTo(defaultValue);
    }

    @Test
    void getString_shouldReturnDefault_whenAddressDoesNotExist() {
        Properties props = new Properties();
        String defaultValue = "Hello";

        String result = AppConfig.getString(props, defaultValue, "test");

        assertThat(result).isEqualTo(defaultValue);
    }
}
