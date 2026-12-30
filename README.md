# JobAggregator

A lightweight Java 25 web application that aggregates job offers in parallel from multiple external providers (Remotive JSON API and DOU XML RSS feeds), normalizes results, caches them in memory, and serves a simple built-in web UI.

## Features

- **Parallel Aggregation:** Queries multiple job providers concurrently using Java virtual threads (`Executors.newVirtualThreadPerTaskExecutor()`) with configurable per-provider timeouts.
- **Built-in Web Server:** Uses `com.sun.net.httpserver.HttpServer` with no heavy web framework. Includes query normalization (`302` redirect), HTML escaping, expandable offer cards, and a safe `/shutdown` endpoint.
- **Data Normalization:**
    - Strips HTML tags from job descriptions using **Jsoup**.
    - Normalizes publication dates across multiple formats (ISO, RFC 1123, `uk`/`ru`/`en` locales, and relative labels like *today* / *yesterday*) into `yyyy-MM-dd HH:mm`.
    - Deduplicates offers by `id` and `url`.
- **In-Memory LRU Cache:** Caches provider results by sorted, lowercased position keywords with configurable TTL and max size (`LinkedHashMap`), filtering by location on read.
- **Location Aliasing:** Matches common multilingual aliases for `remote` (e.g., `віддалено`, `удаленно`, `worldwide`, `anywhere`) and `ukraine` (major cities in Ukrainian, Russian, and English).

## Tech Stack

- **Language:** Java 25 (Virtual Threads, Records)
- **Build Tool:** Gradle (Kotlin DSL)
- **JSON / XML Parsing:** Jackson 3.3.1 (`jackson-databind`, `jackson-dataformat-xml`)
- **HTML Sanitization:** Jsoup 1.24.1
- **Logging:** Logback 1.6.9
- **Testing:** JUnit 6.1.3, AssertJ, Mockito, OkHttp MockWebServer
- **Containerization:** Docker (multi-stage build with `eclipse-temurin:25`)
- **CI:** GitHub Actions (runs `./gradlew test` and `./gradlew assemble` on `main` and `develop`)

## Architecture

```text
src/main/java/com/jobaggregator/
├── Main.java                         # Entry point, wires providers, cache, and web server
├── frontend/
│   └── WebRunner.java                # Embedded HttpServer, routes (/ and /shutdown), HTML rendering
├── service/
│   ├── JobAggregatorService.java     # Core service interface
│   ├── AggregationService.java       # Async parallel fan-out with timeout and title filtering
│   ├── CachedAggregationService.java # Thread-safe LRU cache decorator with TTL and location filter
│   ├── cache/model/CacheEntry.java   # Cached offer list with expiration timestamp
│   └── util/GeneralVocabulary.java   # Multilingual location alias matching
├── client/
│   ├── AbstractJobProvider.java      # Template method for async HTTP calls, parsing, and deduplication
│   ├── model/SearchQuery.java        # Query record (positions, location)
│   └── provider/
│       ├── JobOfferProvider.java     # Provider interface
│       ├── RemotiveJobProvider.java  # Remotive JSON API client
│       └── DouJobProvider.java       # DOU XML RSS feed client (with ID/location extraction)
├── model/
│   └── JobOffer.java                 # Normalized domain record
└── config/
    ├── http/HttpClientProvider.java  # Shared HttpClient on virtual threads with shutdown hook
    ├── mapper/ObjectMapperProvider.java # Shared JsonMapper and XmlMapper instances
    └── property_reader/              # AppConfig loader and typed config records
```

## Quick Start

### Option 1: Docker (Recommended)

Build the image:

```bash
  docker build -t job-aggregator .
```

Run the container:

```bash
  docker run --rm -p 8080:8080 job-aggregator
```

Open your browser and go to:

```text
  http://localhost:8080/
```

### Option 2: Run Locally with Gradle

**Prerequisites:** JDK 25 installed locally.

```bash
  # Run on a random available port (automatically attempts to open the browser)
  ./gradlew run

  # Or run on a specific port
  SERVER_PORT=8080 ./gradlew run
```

To build a standalone distribution:

```bash
  ./gradlew installDist
  ./build/install/JobAggregator/bin/JobAggregator
```

### Stopping the Server

Click **Stop Server** in the web UI (or send a request to `/shutdown`) to gracefully shut down the application. When running in Docker, you can also stop the container with `Ctrl+C`.

## Configuration

Application settings are defined in `src/main/resources/config.properties`. Invalid or missing values automatically fall back to defaults defined in the config records.

| Property | Default (in code) | Description |
| :--- | :--- | :--- |
| `SERVER_PORT` *(env var)* | `0` (`8080` in Docker) | HTTP port to bind (`0` picks a random free port) |
| `server.url` | `http://localhost:` | Base URL used when auto-opening the browser |
| `web.cache.ttl` | `10` | Cache entry TTL in minutes |
| `web.cache.size` | `1000` | Maximum number of cached query keys (LRU eviction) |
| `web.path.main` | `/main.html` | Classpath path to the main UI template |
| `web.path.shutdown` | `/shutdown.html` | Classpath path to the shutdown confirmation page |
| `aggregation.service.timeout` | `30000` (`10000` in properties) | Per-provider aggregation timeout in milliseconds |
| `remotive.provider.url` | `https://remotive.com/api/remote-jobs` | Remotive API endpoint |
| `remotive.provider.handshake.timeout` | `10` | Remotive HTTP request timeout in seconds |
| `dou.provider.url` | `https://jobs.dou.ua/vacancies/feeds/` | DOU RSS feed endpoint |
| `dou.provider.handshake.timeout` | `10` | DOU HTTP request timeout in seconds |

Logging is configured in `src/main/resources/logback.xml` (default level: `INFO`).

## Testing

Run unit and integration tests:

```bash
  ./gradlew test
```

Verify the full build and assembly:

```bash
  ./gradlew assemble
```

## Extending with a New Provider

1. Create a class extending `AbstractJobProvider`.
2. Implement `buildRequests(SearchQuery query)` to construct `HttpRequest` instances.
3. Implement `extractOffers(JsonNode root)` to map the parsed JSON/XML response into `JobOffer` records.
4. Register the new provider in `Main.getProviders(Properties properties)`.