# Java core study plan

Three weeks at about 10 hours a week on the topics to prepare for a job interview, assuming you already know the language basics. Study to JDK 25, the current long-term support release.

## Schedule

| Week | Focus | You are done when you can |
| --- | --- | --- |
| 1 | Generics and collections | Explain HashMap internals and generic wildcards without notes |
| 2 | Concurrency | Write thread-safe code and compare platform and virtual threads |
| 3 | Streams, modern Java, JVM | Solve stream exercises live and diagnose a memory problem |

## Week 1: generics and collections

- [ ] Generics: bounded types, wildcards and PECS, type erasure and its limits
- [ ] HashMap internals: hashing, collisions, resizing, treeified buckets
- [ ] The equals and hashCode contract, and why map keys should be immutable
- [ ] ArrayList vs LinkedList, TreeMap, LinkedHashMap, PriorityQueue, with Big-O
- [ ] Fail-fast iterators, Comparable vs Comparator, immutable collections
- [ ] ConcurrentHashMap and CopyOnWriteArrayList: how and when to use them

*Practise:* How does HashMap.get work? Why is `List<Integer>` not a `List<Number>`? Build an LRU cache.

## Week 2: concurrency

- [ ] Thread lifecycle, race conditions, deadlock and how to prevent it
- [ ] Memory model: happens-before, volatile, synchronized, atomics and CAS
- [ ] ReentrantLock, ReadWriteLock, Semaphore, CountDownLatch
- [ ] Thread pools: sizing, queues, rejection policies, shutdown
- [ ] CompletableFuture: chaining, combining, error handling
- [ ] Virtual threads: when they help, when they do not, pinning changes since JDK 24
- [ ] Scoped values vs ThreadLocal; structured concurrency (preview)

*Practise:* Write a producer and consumer with BlockingQueue. Make a thread-safe singleton. Why is `count++` unsafe on a volatile field?

## Week 3: streams, modern Java and the JVM

- [ ] Streams: lazy evaluation, flatMap, groupingBy, parallel stream risks, gatherers
- [ ] Lambdas, functional interfaces, Optional dos and don’ts
- [ ] Records, sealed types, pattern matching for switch
- [ ] Exceptions: checked vs unchecked, try-with-resources, suppressed exceptions
- [ ] String pool, immutability, StringBuilder
- [ ] Memory areas, G1 and ZGC, memory leaks, heap and thread dumps
- [ ] Class loading, JIT compilation

*Practise:* Find the second-highest salary per department with streams. How would you investigate an OutOfMemoryError?

## Practice project

Build a console order processor across the three weeks, using records, sealed types, streams and virtual threads.

## Weekly routine

- Four sessions of 1.5 hours: read, then code the same topic
- One 3-hour project block
- One hour of review: answer last week’s questions aloud without notes

## Sources

- [JDK 27 release notes](https://www.oracle.com/java/technologies/javase/27-relnote-issues.html)

# Spring Boot 4 study plan

Dec 31, 2026 · @Ruben Stoll

Five weeks at about 10 hours a week: four on Spring Boot, one on a final project. Start after the Java core plan. Build on **Spring Boot 4.2**, because free support for 4.0 ends on 31 December 2026.

## Schedule

| Week | Focus | You are done when you can |
| --- | --- | --- |
| 1 | Boot basics and REST | Build and test a small REST API |
| 2 | Data and transactions | Fix an N+1 query and explain transaction propagation |
| 3 | Security and testing | Secure endpoints with JWT and test them |
| 4 | Production and new Boot 4 features | Add metrics, traces, health checks and a container image |
| 5 | Final project and review | Demo the project and answer the checklist aloud |

## Spring Boot 4

Spring Boot 4 runs on Spring Framework 7 and needs Java 17 or later.

**Fundamentals (weeks 1 to 3)**

- [ ] Dependency injection, bean lifecycle, auto-configuration, starters
- [ ] Configuration properties, profiles, logging
- [ ] Spring MVC, validation, error handling
- [ ] Spring Data JPA, transactions, Flyway or Liquibase
- [ ] Spring Security 7, OAuth2 and JWT
- [ ] JUnit, Mockito, test slices, Testcontainers 2

**What is new (week 4)**

| Feature | Since | Why study it |
| --- | --- | --- |
| Smaller, focused modules and starters | 4.0 | Changes which dependencies you declare |
| API versioning for MVC and WebFlux | 4.0 | Evolve APIs without breaking clients |
| HTTP service clients (`@HttpExchange` interfaces) | 4.0 | Less client boilerplate |
| Jackson 3 (Jackson 2 deprecated) | 4.0 | Main migration hazard |
| JSpecify null-safety | 4.0 | Catches null errors early |
| OpenTelemetry starter | 4.0 | Metrics and traces over OTLP |
| RestTestClient | 4.0 | Simpler REST tests |
| gRPC support | 4.1 | Service-to-service calls |
| Outbound address blocking | 4.1 | Protects against SSRF |
| AMQP 1.0 support | 4.2 | Messaging with RabbitMQ and others |

Also review from Spring Framework 7: the built-in `@Retryable` and `@ConcurrencyLimit` annotations.

**Related projects, after the basics**

- [ ] Spring Modulith: structure a monolith into modules (first choice)
- [ ] Spring AI 2: model calls, tools, retrieval
- [ ] Spring Batch 6 and Spring for Apache Kafka, if your work needs them

**If you maintain 3.x apps:** upgrade to 3.5 first, then move to 4.x with the [migration guide](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide).

## Practice projects

Grow one codebase, an order management service, so each week builds on the last.

| Weeks | Build | Practises |
| --- | --- | --- |
| 1 to 2 | REST API with PostgreSQL | Validation, JPA, migrations, API versioning |
| 3 | Login and roles, full test suite | Security, Testcontainers, RestTestClient |
| 4 | Second service for payments | HTTP service client, retries, OpenTelemetry, Docker |
| 5 | Modules and events, or an AI assistant | Spring Modulith or Spring AI |

## Weekly routine

- Four sessions of 1.5 hours: read, then code the same topic
- One 3-hour project block
- One hour of review: answer last week’s items aloud without notes

## Sources

- [Spring Boot 4.0 release notes](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Release-Notes)
- [Spring release highlights, 4.1](https://spring.io/projects/release-highlights/)
- [Spring Boot 4.2.0-M1 news](https://infoq.com/news/2026/08/spring-news-roundup-aug17-2026), for AMQP 1.0
- [Spring Boot 4.0.11 and end of free support](https://spring.io/blog/2026/12/17/spring-boot-4-0-11-available-now/)
- [Spring Boot reference documentation](https://docs.spring.io/spring-boot/)
