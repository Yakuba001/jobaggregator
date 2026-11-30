package com.jobaggregator.http.mapper;

import com.jobaggregator.http.mapper.util.HtmlUtils;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

public final class HtmlToTextDeserializer extends ValueDeserializer<String> {

    @Override
    public String deserialize(JsonParser p, DeserializationContext ctxt) throws JacksonException {
        return HtmlUtils.cleanHtml(p.getString());
    }
}
