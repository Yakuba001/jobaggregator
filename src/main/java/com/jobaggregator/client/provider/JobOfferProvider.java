package com.jobaggregator.client.provider;

import com.jobaggregator.client.model.SearchQuery;
import com.jobaggregator.model.JobOffer;

import java.util.List;

public interface JobOfferProvider {

    List<JobOffer> fetchJobs(SearchQuery query);
    List<JobOffer> mapToJob(String body);
}
