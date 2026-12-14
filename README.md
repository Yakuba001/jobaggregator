# Job Aggregator

Асинхронный CLI-агрегатор IT-вакансий на Java, собирающий и нормализующий предложения с нескольких площадок в единый формат[cite: 1, 2, 4, 9].

## Стек и требования

* **Java 21+** (используются Virtual Threads, Record-классы, Pattern Matching в `switch`, `SequencedCollection`)[cite: 1, 4, 8, 10, 21]
* **HTTP-клиент:** стандартный `java.net.http.HttpClient`[cite: 10]
* **Парсинг:** Jackson 3 (`tools.jackson.databind`), Jsoup (HTML-скрейпинг и очистка тегов)[cite: 11, 13, 18]
* **Тестирование:** JUnit 5, AssertJ, встроенный `com.sun.net.httpserver.HttpServer`[cite: 20, 21, 22]

## Поддерживаемые источники

| Источник | Механизм сбора | Особенности реализации |
| :--- | :--- | :--- |
| **Remotive** | REST API (`GET /api/remote-jobs?search=...`) | Десериализация JSON, очистка HTML-описаний через кастомный `HtmlToTextDeserializer`[cite: 5, 12, 14] |
| **RemoteOK** | REST API (`GET /api`) | Пропуск мета-объекта (индекс `0`), фильтрация по ключевым словам и тегам[cite: 15] |
| **DOU.ua** | HTML + XHR пагинация (`POST /vacancies/xhr-load/`) | Извлечение `csrftoken` из cookie, джиттер между запросами (`1500 мс ± 50%`), парсинг локализованных дат[cite: 18] |

## Архитектура проекта

```text
com.jobaggregator
├── Main.java                       # Точка входа, инициализация поиска и корректный shutdown ресурсов
├── input/
│   └── UrlAggregator.java          # Реестр базовых URL провайдеров[cite: 9]
├── client/
│   ├── JobClient.java              # Контракт клиента (supports + fetchJobsJson)[cite: 17]
│   ├── JobClientRegistry.java      # Маршрутизация URL -> конкретный клиент[cite: 16]
│   ├── AbstractAggregator.java     # Базовый HTTP-клиент, защита от OOM (лимит 10 МБ на ответ), парсинг дат
│   ├── RemotiveJobClient.java      # Клиент Remotive[cite: 14]
│   ├── RemoteOkJobClient.java      # Клиент RemoteOK[cite: 15]
│   └── DouJobClient.java           # Скрейпер DOU с поддержкой CSRF и XHR-пагинации[cite: 18]
├── http/
│   ├── HttpClientProvider.java     # Singleton HttpClient на виртуальных потоках с CookieManager[cite: 10]
│   └── mapper/
│       ├── ObjectMapperProvider.java   # Конфигурация Jackson JsonMapper[cite: 11]
│       ├── HtmlToTextDeserializer.java # Десериализатор HTML -> Plain Text[cite: 12]
│       └── util/HtmlUtils.java         # Обертка над Jsoup для очистки разметки[cite: 13]
├── model/
│   ├── JobOffer.java               # Унифицированная модель вакансии (record) с форматированием вывода[cite: 4]
│   ├── remotive/RawResponse.java   # Промежуточный DTO ответов и маппинг в JobOffer[cite: 5]
│   └── mapper/
│       ├── OfferSource.java        # Контракт преобразования сырых данных в List<JobOffer>[cite: 6]
│       ├── Formattable.java        # Контракт текстового представления[cite: 7]
│       └── ConverterDto.java         # Рекурсивный конвертер коллекций и DTO в строку[cite: 8]
├── service/
│   └── JobService.java             # Оркестрация асинхронных запросов через CompletableFuture[cite: 2]
└── output/
    └── ConsolePrinter.java         # Потокобезопасный вывод результатов в UTF-8[cite: 3]