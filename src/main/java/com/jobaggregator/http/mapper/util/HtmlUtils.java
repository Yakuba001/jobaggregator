package com.jobaggregator.http.mapper.util;

import org.jsoup.Jsoup;

public final class HtmlUtils {

    private HtmlUtils() {}

    public static String cleanHtml(String html) {
        if (html == null || html.isBlank()) {
            return html;
        }
        return Jsoup.parse(html).text();
    }
}
