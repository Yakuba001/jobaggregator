package com.jobaggregator.client;

import com.jobaggregator.http.mapper.util.HtmlUtils;
import com.jobaggregator.model.remotive.RemotiveResponse;
import tools.jackson.databind.JsonNode;

import java.net.URI;
import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class RemoteOkJobClient extends AbstractAggregator {

    public CompletableFuture<RemotiveResponse> fetchJobsJson(String url) {
        URI uri = URI.create(url);
        return fetchJobs(uri);
    }

    @Override
    RemotiveResponse fetchLogic(String responseBody) {
        JsonNode root = mapper.readTree(responseBody);
        List<RemotiveResponse.Job> jobList = new ArrayList<>();
        for (int i = 1; i < root.size(); i++) {
            JsonNode jobNode = root.get(i);
            String title = jobNode.path("position").asString().toLowerCase();
            String tags = jobNode.path("tags").toString().toLowerCase();
            LocalDateTime date = parseDate(jobNode.path("date").asString(),
                    jobNode.path("epoch").asLong());
            if (title.contains("java") || tags.contains("java")) {
                RemotiveResponse.Job job = new RemotiveResponse.Job(
                        jobNode.path("url").asString(),
                        jobNode.path("position").asString(),
                        date,
                        jobNode.path("location").asString(),
                        HtmlUtils.cleanHtml(jobNode.path("description").asString())
                );
                jobList.add(job);
            }
        }
        return new RemotiveResponse(jobList);
    }
}
