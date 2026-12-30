package com.jobaggregator.client.provider;

import com.jobaggregator.model.JobOffer;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import java.io.IOException;

public abstract class AbstractMockServer {

    protected MockWebServer server = new MockWebServer();

    @BeforeEach
    void baseSetUp() throws IOException {
        server.start();
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    protected final void stubRemotiveResponse(int id, String title, int statusCode) {
        String responseBody = """
            {
              "jobs": [
                {
                  "id": %d,
                  "url": "https://remotive.com",
                  "title": "%s",
                  "description": "<p>Test description</p>",
                  "candidate_required_location": "Remote",
                  "publication_date": "2026-12-22"
                }
              ]
            }
            """.formatted(id, title);
        server.enqueue(new MockResponse.Builder()
                .code(statusCode)
                .addHeader("Content-Type", "application/json")
                .body(responseBody)
                .build());
    }

    protected final void stubDouResponse(String pos, String url, int statusCode) {
        String responseBody = """
            <?xml version="1.0" encoding="utf-8"?>
            <rss version="2.0">
              <channel>
                <item>
                  <title>%s in TestCompany, Remote</title>
                  <link>%s</link>
                  <description>&lt;p&gt;Test description&lt;/p&gt;</description>
                  <pubDate>2026-12-22</pubDate>
                  <guid>%s</guid>
                </item>
              </channel>
            </rss>
            """.formatted(pos, url, url);
        server.enqueue(new MockResponse.Builder()
                .code(statusCode)
                .addHeader("Content-Type", "application/xml")
                .body(responseBody)
                .build());
    }

    protected final JobOffer getExpectedOffer(String source, long id, String url, String title) {
        return new JobOffer(
                source,
                id,
                url,
                title,
                "<p>Test description</p>",
                "Remote",
                "2026-12-22");
    }
}
