package com.jobaggregator.input;

import java.util.List;

public final class UrlAggregator {

    private static final String REMOTIVE_URL = "https://remotive.com/api/remote-jobs";
    private static final String REMOTE_OK_URL = "https://remoteok.com/api";

    public static List<String> fetchUrls() {
        return List.of(REMOTIVE_URL, REMOTE_OK_URL);
    }
}
