# Spring Web MVC Cheat Sheet

## Core concepts and request lifecycle

Spring MVC is a Servlet-based web framework built on the **front controller** pattern: one `DispatcherServlet` receives requests and delegates the work.

1. Request passes through the servlet **filters**.
2. `DispatcherServlet` asks `HandlerMapping` for the handler and its interceptor chain.
3. Interceptors run `preHandle`.
4. `HandlerAdapter` resolves arguments and invokes the controller method.
5. The return value is processed:
   - REST: `HttpMessageConverter` writes the body (JSON via Jackson).
   - Views: `ViewResolver` turns the view name into a `View`.
6. Interceptors run `postHandle`, the view renders, then `afterCompletion` runs.

Exceptions from mapping or the handler go to `HandlerExceptionResolver`.

| Topic | Know this |
| --- | --- |
| MVC roles | Model = data, View = rendering, Controller = request handling |
| Contexts | Root context (services, repositories) is the parent of the servlet context (controllers, resolvers) |
| Spring Boot | Auto-configures `DispatcherServlet`, converters and embedded Tomcat |
| `@EnableWebMvc` | In Boot it switches off MVC auto-configuration; implement `WebMvcConfigurer` to customize instead |
| Versions | Spring 6+ needs Java 17 and `jakarta.*` packages; Spring 7 ships with Boot 4 |
| MVC vs WebFlux | Thread per request and blocking, versus non-blocking reactive streams |

## Controllers, mapping and data binding

`@RestController` is `@Controller` plus `@ResponseBody`: return values become the response body, not view names.

| Annotation | Purpose |
| --- | --- |
| `@RequestMapping` | Map path, method, params, headers, `consumes`, `produces` |
| `@GetMapping`, `@PostMapping`, `@PutMapping`, `@PatchMapping`, `@DeleteMapping` | Method-specific shortcuts |
| `@PathVariable` | Value from the URI path: `/users/{id}` |
| `@RequestParam` | Query or form parameter: `?page=2`; required by default |
| `@RequestBody` | Deserialize the body with a message converter |
| `@ModelAttribute` | Bind request parameters to an object, or add model data |
| `@RequestHeader`, `@CookieValue` | Read headers and cookies |
| `@ResponseStatus` | Set a fixed status code |
| `@SessionAttributes` | Keep model attributes in the session across requests |

```java
@RestController
@RequestMapping("/users")
class UserController {
    private final UserService service;

    UserController(UserService service) { this.service = service; }

    @GetMapping("/{id}")
    UserDto get(@PathVariable Long id) {
        return service.find(id);
    }

    @PostMapping
    ResponseEntity<UserDto> create(@Valid @RequestBody CreateUser body) {
        UserDto user = service.create(body);
        return ResponseEntity.created(URI.create("/users/" + user.id())).body(user);
    }
}
```

- Controllers are singletons, so keep no mutable request state in fields.
- Prefer constructor injection.
- Return DTOs, not JPA entities, to avoid lazy-loading errors, data leaks and over-posting.

## Validation, errors, filters and interceptors

Handle errors centrally with `@RestControllerAdvice` and `@ExceptionHandler`.

- `@Valid` triggers Bean Validation (`@NotNull`, `@Size`, `@Email`); `@Validated` adds validation groups.
- A failed `@RequestBody` check throws `MethodArgumentNotValidException` (400).
- A `BindingResult` right after the validated argument lets you handle errors yourself.
- `ProblemDetail` is the built-in RFC 9457 error format.

```java
@RestControllerAdvice
class ApiErrors {
    @ExceptionHandler(UserNotFoundException.class)
    ProblemDetail notFound(UserNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }
}
```

|  | Filter | Interceptor | AOP advice |
| --- | --- | --- | --- |
| Level | Servlet container | Spring MVC | Spring bean methods |
| Sees | Raw request and response | Also the matched handler | Method arguments and return value |
| Typical use | Security, CORS, logging, encoding | Auth checks, locale, timing | Transactions, auditing, caching |

Spring Security runs as a filter chain, so it acts before `DispatcherServlet`.

## REST, async and testing

| Method | Safe | Idempotent | Typical success |
| --- | --- | --- | --- |
| GET | Yes | Yes | 200 |
| POST | No | No | 201 |
| PUT | No | Yes | 200 or 204 |
| PATCH | No | Not guaranteed | 200 or 204 |
| DELETE | No | Yes | 204 |

- **Content negotiation:** the `Accept` header and `produces` pick the converter; no match gives 406, an unsupported `Content-Type` gives 415.
- **CORS:** `@CrossOrigin` locally, `WebMvcConfigurer.addCorsMappings` globally.
- **CSRF:** keep protection on for cookie or session authentication.
- **Async:** `Callable`, `DeferredResult` or `CompletableFuture` free the servlet thread; `SseEmitter` streams events.
- **Virtual threads:** `spring.threads.virtual.enabled=true` on Java 21+.
- **HTTP clients:** `RestClient` (blocking), `WebClient` (reactive); `RestTemplate` is the legacy option.

| Test tool | Loads |
| --- | --- |
| `@WebMvcTest` + `MockMvc` | Web layer only; mock services with `@MockitoBean` |
| `@SpringBootTest` | Full application context |
| Plain unit test | No Spring; construct the controller directly |

## Common interview questions

| Question | Short answer |
| --- | --- |
| What does `DispatcherServlet` do? | Front controller that routes requests and coordinates mapping, invocation and response |
| `@Controller` vs `@RestController`? | The first usually returns view names; the second writes the body |
| `@PathVariable` vs `@RequestParam`? | Path segment identifies a resource; query parameter filters or pages |
| `@RequestBody` vs `@ModelAttribute`? | Whole body through a converter, versus parameter and form binding |
| `HandlerMapping` vs `HandlerAdapter`? | One finds the handler; the other knows how to call it |
| How is JSON produced? | `HttpMessageConverter` using Jackson |
| Why `ResponseEntity`? | Control over status, headers and body |
| `redirect:` vs `forward:`? | New client request and URL change, versus internal server dispatch |
| What are flash attributes? | Data that survives one redirect (Post/Redirect/Get) |
| Are controllers thread-safe? | Not automatically; they are shared singletons |
| Where does `@Transactional` belong? | Usually the service layer |
