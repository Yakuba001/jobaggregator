package com.jobaggregator.client;

import com.jobaggregator.http.mapper.util.HtmlUtils;
import com.jobaggregator.model.remotive.RawResponse;
import tools.jackson.databind.JsonNode;

import java.net.URI;
import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class RemoteOkJobClient extends AbstractAggregator implements JobClient {

    @Override
    public boolean supports(String url) {
        return url != null && url.startsWith("https://remoteok.com/api");
    }

    @Override
    public List<CompletableFuture<RawResponse>> fetchJobsJson(String url, List<String> params) {
        List<URI> uri = List.of(URI.create(url));
        return fetchJobs(uri);
    }

    @Override
    protected RawResponse mappingLogic(String responseBody) {
        JsonNode root = mapper.readTree(responseBody);
        List<RawResponse.Job> jobList = new ArrayList<>();
        for (int i = 1; i < root.size(); i++) {
            JsonNode jobNode = root.get(i);
            String title = jobNode.path("position").asString().toLowerCase();
            String tags = jobNode.path("tags").toString().toLowerCase();
            LocalDateTime date = parseDate(jobNode.path("date").asString(),
                    jobNode.path("epoch").asLong());
            if (title.contains("java") || tags.contains("java")) {
                RawResponse.Job job = new RawResponse.Job(
                        jobNode.path("url").asString(),
                        jobNode.path("position").asString(),
                        date,
                        jobNode.path("location").asString(),
                        HtmlUtils.cleanHtml(jobNode.path("description").asString())
                );
                jobList.add(job);
            }
        }
        return new RawResponse(jobList);
    }
}
