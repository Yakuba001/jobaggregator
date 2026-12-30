package com.jobaggregator.service;

import com.jobaggregator.client.model.SearchQuery;
import com.jobaggregator.model.JobOffer;

import java.util.List;

public interface JobAggregatorService {

    List<JobOffer> fetchJobOffers(SearchQuery query);
}
