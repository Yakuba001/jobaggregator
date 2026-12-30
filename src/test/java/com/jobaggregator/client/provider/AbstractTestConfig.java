package com.jobaggregator.client.provider;

import com.jobaggregator.client.model.SearchQuery;
import com.jobaggregator.model.JobOffer;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.util.List;

@ExtendWith(MockitoExtension.class)
public abstract class AbstractTestConfig {

    @Mock
    protected HttpClient client;
    @Mock
    protected HttpResponse<String> response;

    protected JobOfferProvider jobProvider;

    protected final SearchQuery testQuery = new SearchQuery(List.of(" Java Developer  "), null);
    protected final int testHandshakeTimeout = 1;
    protected final String remotiveUrl = "https://remotive.com";
    protected final String douUrl = "https://dou.com";
    protected static final String USER_AGENT_TEMPLATE = "Mozilla/5.0 (Windows NT 10.0; Win64; x64)" +
            " AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";

    protected final String getJsonMockResponse(String url) {
        return """
                {
                  "jobs": [
                    {
                      "id": 123,
                      "url": "%s",
                      "title": "Java Developer",
                      "description": "<p>Test description</p>",
                      "candidate_required_location": "Remote",
                      "publication_date": "2026-12-22"
                    }
                  ]
                }
                """.formatted(url);
    }

    protected final String getXmlMockResponse(String url) {
        return """
            <?xml version="1.0" encoding="utf-8"?>
            <rss version="2.0">
              <channel>
                <item>
                  <title>Java Developer</title>
                  <link>%s/vacancies/123/</link>
                  <description>&lt;p&gt;Test description&lt;/p&gt;</description>
                  <pubDate>2026-12-22</pubDate>
                  <guid>%s/vacancies/123/</guid>
                </item>
              </channel>
            </rss>
            """.formatted(url, url);
    }

    protected final JobOffer getExpectedOffer(String source, String url) {
        return new JobOffer(
                source,
                123L,
                url,
                "Java Developer",
                "<p>Test description</p>",
                "Remote",
                "2026-12-22");
    }
}
