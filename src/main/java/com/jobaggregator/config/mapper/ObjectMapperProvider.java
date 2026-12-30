package com.jobaggregator.config.mapper;

import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.dataformat.xml.XmlMapper;
import tools.jackson.dataformat.xml.XmlReadFeature;

public final class ObjectMapperProvider {

    private static final ObjectMapper JSON_MAPPER = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(DeserializationFeature.ACCEPT_EMPTY_STRING_AS_NULL_OBJECT)
            .build();
    private static final XmlMapper XML_MAPPER = XmlMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(XmlReadFeature.EMPTY_ELEMENT_AS_NULL)
            .build();

    private ObjectMapperProvider() {
        throw new UnsupportedOperationException("Utility class");
    }

    public static ObjectMapper getJsonMapper() {
        return JSON_MAPPER;
    }

    public static XmlMapper getXmlMapper() {
        return XML_MAPPER;
    }
}
