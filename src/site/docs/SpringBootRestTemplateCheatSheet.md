# Spring Boot RestTemplate Cheat Sheet

## Basics and setup

`RestTemplate` is Spring's synchronous, blocking HTTP client, and new code should use `RestClient` instead.

**Status:** Spring [announced](https://spring.io/blog/2025/09/30/the-state-of-http-clients-in-spring) deprecation intent in Framework 7.0, planned `@Deprecated` for 7.1 and removal in 8.0. The [reference docs](https://docs.spring.io/spring-framework/reference/integration/rest-clients.html) already call it deprecated.

Spring Boot does not create a `RestTemplate` bean. Build one from the auto-configured `RestTemplateBuilder`:

```java
@Configuration
class ClientConfig {
    @Bean
    RestTemplate restTemplate(RestTemplateBuilder builder) {
        return builder
                .rootUri("https://api.example.com")
                .connectTimeout(Duration.ofSeconds(2))
                .readTimeout(Duration.ofSeconds(5))
                .build();
    }
}
```

- On Boot 4, add `spring-boot-starter-restclient`.
- `connectTimeout` and `readTimeout` exist from Boot 3.4; older versions use `setConnectTimeout` and `setReadTimeout`.
- It is thread-safe once configured, so share one bean.

## Main methods

`getForObject` returns only the body; `getForEntity` also returns status and headers.

| Method | HTTP | Returns |
| --- | --- | --- |
| `getForObject` | GET | Body |
| `getForEntity` | GET | `ResponseEntity` |
| `postForObject` | POST | Body |
| `postForEntity` | POST | `ResponseEntity` |
| `postForLocation` | POST | `Location` URI |
| `put` | PUT | Nothing |
| `patchForObject` | PATCH | Body |
| `delete` | DELETE | Nothing |
| `headForHeaders` | HEAD | Headers |
| `optionsForAllow` | OPTIONS | Allowed methods |
| `exchange` | Any | `ResponseEntity`, with custom headers and generic types |
| `execute` | Any | Lowest level, using request and response callbacks |

```java
User user = restTemplate.getForObject("/users/{id}", User.class, 42);

ResponseEntity<User> created =
        restTemplate.postForEntity("/users", new CreateUser("Ana"), User.class);

HttpHeaders headers = new HttpHeaders();
headers.setBearerAuth(token);

ResponseEntity<List<User>> users = restTemplate.exchange(
        "/users", HttpMethod.GET, new HttpEntity<>(headers),
        new ParameterizedTypeReference<List<User>>() {});
```

- `ParameterizedTypeReference` keeps the generic type that erasure would lose.
- PATCH fails with the `HttpURLConnection`-based factory; use Apache HttpClient or the JDK `HttpClient` factory.

## Errors, timeouts, interceptors and testing

By default, 4xx and 5xx responses throw exceptions.

| Exception | When |
| --- | --- |
| `HttpClientErrorException` | 4xx response |
| `HttpServerErrorException` | 5xx response |
| `ResourceAccessException` | I/O failure such as a timeout or refused connection |
| `RestClientException` | Base class of all of these |

- Customize with a `ResponseErrorHandler`.
- Always set timeouts, or a slow service can tie up your request threads.
- Retry only idempotent calls; add a circuit breaker (Resilience4j) for failing dependencies.
- Use `ClientHttpRequestInterceptor` for auth headers, logging and correlation IDs.

```java
ClientHttpRequestInterceptor auth = (request, body, execution) -> {
    request.getHeaders().setBearerAuth(tokens.current());
    return execution.execute(request, body);
};
```

Test with `MockRestServiceServer`, which fakes the server without network calls:

```java
MockRestServiceServer server = MockRestServiceServer.createServer(restTemplate);
server.expect(requestTo("/users/42"))
      .andRespond(withSuccess("{\"id\":42}", MediaType.APPLICATION_JSON));

client.findUser(42);
server.verify();
```

## Alternatives and common questions

|  | `RestTemplate` | `RestClient` | `WebClient` |
| --- | --- | --- | --- |
| Style | Template methods | Fluent | Fluent, reactive |
| Execution | Blocking | Blocking | Non-blocking |
| Since | Spring 3.0 | Spring 6.1 | Spring 5.0 |
| Use for | Existing code | New synchronous code | Reactive or streaming |

```java
User user = restClient.get()
        .uri("/users/{id}", 42)
        .retrieve()
        .body(User.class);
```

| Question | Short answer |
| --- | --- |
| How do you migrate? | `RestClient.create(restTemplate)` reuses its configuration, then move calls gradually |
| How is JSON converted? | `HttpMessageConverter` using Jackson |
| Why use the builder over `new RestTemplate()`? | It applies Boot's converters and customizers, including observability |
| How do you enable connection pooling? | Use a pooling request factory, such as Apache HttpClient |
| How do you send headers? | `exchange` with `HttpEntity`, or an interceptor for every call |
| How do you call a service by name? | `@LoadBalanced` with Spring Cloud LoadBalancer |
