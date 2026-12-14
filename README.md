# Job Aggregator

An asynchronous CLI aggregator for IT job listings in Java that collects and normalizes offers from multiple platforms into a unified format.

## Stack and Requirements

* **Java 21+** (uses Virtual Threads, Record classes, Pattern Matching in `switch`, `SequencedCollection`)
* **HTTP Client:** standard `java.net.http.HttpClient`
* **Parsing:** Jackson 3 (`tools.jackson.databind`), Jsoup (HTML scraping and tag cleanup)
* **Testing:** JUnit 5, AssertJ, built-in `com.sun.net.httpserver.HttpServer`

## Supported Sources

| Source | Collection Mechanism | Implementation Details |
| :--- | :--- | :--- |
| **Remotive** | REST API (`GET /api/remote-jobs?search=...`) | JSON deserialization, HTML description cleanup via custom `HtmlToTextDeserializer` |
| **RemoteOK** | REST API (`GET /api`) | Skipping meta-object (index `0`), filtering by keywords and tags |
| **DOU.ua** | HTML + XHR pagination (`POST /vacancies/xhr-load/`) | Extracting `csrftoken` from cookie, jitter between requests (`1500 ms ± 50%`), parsing localized dates |

## Project Architecture

```text
com.jobaggregator
├── Main.java                       # Entry point, search initialization, and graceful resource shutdown
├── input/
│   └── UrlAggregator.java          # Registry of provider base URLs
├── client/
│   ├── JobClient.java              # Client contract (supports + fetchJobsJson)
│   ├── JobClientRegistry.java      # Routing URL -> specific client
│   ├── AbstractAggregator.java     # Base HTTP client, OOM protection (10 MB response limit), date parsing
│   ├── RemotiveJobClient.java      # Remotive client
│   ├── RemoteOkJobClient.java      # RemoteOK client
│   └── DouJobClient.java           # DOU scraper with CSRF support and XHR pagination
├── http/
│   ├── HttpClientProvider.java     # Singleton HttpClient on virtual threads with CookieManager
│   └── mapper/
│       ├── ObjectMapperProvider.java   # Jackson JsonMapper configuration
│       ├── HtmlToTextDeserializer.java # HTML -> Plain Text deserializer
│       └── util/HtmlUtils.java         # Wrapper over Jsoup for markup cleanup
├── model/
│   ├── JobOffer.java               # Unified job offer model (record) with output formatting
│   ├── remotive/RawResponse.java   # Intermediate response DTOs and mapping to JobOffer
│   └── mapper/
│       ├── OfferSource.java        # Contract for transforming raw data into List<JobOffer>
│       ├── Formattable.java        # Text representation contract
│       └── ConverterDto.java         # Recursive converter of collections and DTOs to string
├── service/
│   └── JobService.java             # Orchestration of asynchronous requests via CompletableFuture
└── output/
    └── ConsolePrinter.java         # Thread-safe output of results in UTF-8