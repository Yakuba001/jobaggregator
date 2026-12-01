package com.jobaggregator;

import com.jobaggregator.http.HttpClientProvider;
import com.jobaggregator.service.JobService;

import java.util.*;

public class Main {

    static void main() {
        JobService.initAggregator(List.of("Java", "Python"));

        HttpClientProvider.shutdown();
    }
}
