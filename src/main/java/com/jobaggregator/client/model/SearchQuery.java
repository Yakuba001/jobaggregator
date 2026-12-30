package com.jobaggregator.client.model;

import java.util.List;

public record SearchQuery(
        List<String> positions,
        String location
) {
}
