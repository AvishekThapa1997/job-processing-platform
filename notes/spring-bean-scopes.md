# Spring Bean Scopes

## 1. What is a bean scope?

A bean scope defines the lifecycle and visibility boundary of a Spring bean instance: how Spring creates instances and how long those instances are associated with the container or web context.

The important scopes for our Spring learning are `singleton`, `prototype`, `request`, `session`, `application`, and `websocket`.

## 2. Singleton scope

Singleton is the default Spring bean scope. Spring creates one instance per bean definition per Spring IoC container and reuses that instance whenever the bean is requested from that container.

```java
@Component
public class JobService {
    // One instance per bean definition in this Spring container.
}
```

You can declare it explicitly, although this is usually unnecessary:

```java
@Component
@Scope(ConfigurableBeanFactory.SCOPE_SINGLETON)
public class JobService {
}
```

### Multiple containers

Singleton does not mean one instance per Java class across the entire JVM. If an application creates two independent Spring `ApplicationContext` instances, each context manages its own singleton instance for the same bean definition.

```java
ConfigurableApplicationContext context1 =
    SpringApplication.run(
        JobProcessingPlatformApplication.class,
        "--server.port=8081"
    );

ConfigurableApplicationContext context2 =
    SpringApplication.run(
        JobProcessingPlatformApplication.class,
        "--server.port=8082"
    );

IJobService service1 = context1.getBean(JobServiceImpl.class);
IJobService service2 = context2.getBean(JobServiceImpl.class);

System.out.println(service1 == service2); // false

context1.close();
context2.close();
```

Each `SpringApplication.run(...)` call above starts a separate application context and embedded web application.

### Industry consideration: singleton beans and thread safety

Singleton beans are shared by all components that receive that bean from the same container. Multiple request threads can therefore access the same instance concurrently.

Prefer stateless singleton services. Keep request-specific or job-specific values in method-local variables rather than mutable instance fields.

This shared mutable counter is not automatically thread-safe:

```java
@Component
public class JobService {

    private int processedJobs = 0;

    public void processJob() {
        processedJobs++;
    }
}
```

`processedJobs++` is not an atomic operation. Concurrent calls can cause a race condition and lost updates. Thread safety, synchronization, and atomic variables will be covered in the Java Concurrency track.

## 3. Prototype scope

Prototype scope tells Spring to create a new bean instance each time the bean is requested from the container.

```java
@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class JobExecutionContext {
}
```

For example:

```java
JobExecutionContext first =
    context.getBean(JobExecutionContext.class);

JobExecutionContext second =
    context.getBean(JobExecutionContext.class);

System.out.println(first == second); // false
```

Each lookup creates a different prototype instance.

### Prototype lifecycle

Spring creates and initializes a prototype bean, including dependency injection and initialization callbacks such as `@PostConstruct`. After Spring hands the instance to the caller, the caller is responsible for its ongoing use and cleanup. Spring does not automatically invoke prototype destruction callbacks when the application context shuts down.

If a prototype bean owns resources that need cleanup, arrange that cleanup explicitly.

## 4. Injecting a prototype bean into a singleton

Consider a prototype bean:

```java
@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class JobExecutionContext {
}
```

And a singleton service:

```java
@Component
public class JobService {

    private final JobExecutionContext executionContext;

    public JobService(JobExecutionContext executionContext) {
        this.executionContext = executionContext;
    }
}
```

The singleton `JobService` is created once. Spring resolves the prototype dependency when creating that singleton and injects one prototype instance. The singleton then retains that same reference.

If multiple components inject `JobService`, they receive the same singleton `JobService` and therefore access the same injected `JobExecutionContext`.

**Important:** Prototype scope does not create a new instance every time a field is accessed. A new instance is created when Spring is asked to resolve the prototype bean.

### Obtaining a fresh prototype instance with `ObjectProvider`

If a singleton needs a new prototype object for each operation, inject `ObjectProvider<T>` instead:

```java
@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class JobExecutionContext {

    public void execute() {
        System.out.println("Executing job...");
    }
}
```

```java
@Component
public class JobService {

    private final ObjectProvider<JobExecutionContext> contextProvider;

    public JobService(
            ObjectProvider<JobExecutionContext> contextProvider) {
        this.contextProvider = contextProvider;
    }

    public void processJob() {
        JobExecutionContext context = contextProvider.getObject();
        context.execute();
    }
}
```

Each call to `contextProvider.getObject()` asks Spring to resolve the prototype bean again, resulting in a new instance.

Injecting the provider does not itself request the prototype instance. If `getObject()` is never called, no prototype instances are created through that provider.

This is deferred bean lookup. It is similar in spirit to lazy evaluation, but it is not the same mechanism as Java Stream laziness.

## 5. Request scope

Request scope creates one bean instance per HTTP request. The instance is associated with the current web request and is available during that request's processing.

```java
@Component
@RequestScope
public class RequestContext {

    @PostConstruct
    public void initialize() {
        System.out.println("Request context initialized");
    }

    @PreDestroy
    public void cleanup() {
        System.out.println("Request context cleaned up");
    }
}
```

The bean is generally created when first accessed during the request, not necessarily at the exact instant the request arrives.

When request processing completes, Spring's request scope cleans up the bean and invokes applicable destruction callbacks.

Detailed request-scope behavior, including asynchronous request processing and injection into singleton services, will be covered during Spring Boot REST API development.

## 6. Session scope

Session scope creates one bean instance per HTTP session. Multiple requests associated with the same HTTP session share that bean instance.

```java
@Component
@SessionScope
public class UserSession {

    private final List<String> items = new ArrayList<>();

    public void addItem(String item) {
        items.add(item);
    }

    public List<String> getItems() {
        return items;
    }
}
```

Example: a shopping cart whose state needs to survive across multiple requests in the same HTTP session.

The bean is generally created when first accessed during that session. It remains associated with the session until the session ends or is invalidated, at which point Spring performs applicable cleanup.

### How does Spring identify the HTTP session?

In a typical servlet application:

1. The server creates an HTTP session when needed.
2. The server sends the session identifier to the browser, commonly in a cookie such as `JSESSIONID`.
3. The browser sends that cookie with subsequent applicable requests.
4. The servlet container uses the identifier to associate the request with the existing HTTP session.
5. Spring resolves the session-scoped bean associated with that session.

A user and an HTTP session are not identical:

- One user can have multiple sessions, such as in different browsers.
- An HTTP session can exist before a user authenticates.
- A session can expire while the user account continues to exist.

Session-based authentication and stateless JWT authentication will be covered during Spring Security and REST API development.

## 7. Request scope vs Session scope

| Scenario | Request scope | Session scope |
|---|---|---|
| First request in a session | Instance A | Instance A |
| Second request in the same session | Instance B | Instance A |
| Third request in the same session | Instance C | Instance A |
| Request in a different session | New request instance | New session instance |

Remember:

- **Request:** one instance per HTTP request.
- **Session:** one instance per HTTP session, shared across requests in that session.

A JWT does not automatically create or identify an HTTP session. Stateless REST APIs generally do not rely on session-scoped state.

## 8. Application scope

Application scope creates one bean instance per bean definition per `ServletContext`.

```java
@Component
@ApplicationScope
public class ApplicationMetrics {
}
```

It is a web-specific scope and is associated with the servlet web application's `ServletContext`.

### Singleton vs Application scope

| Singleton | Application |
|---|---|
| One instance per bean definition per Spring IoC container | One instance per bean definition per `ServletContext` |
| Core Spring scope | Web-specific scope |
| Works in non-web Spring applications | Requires a web application |

In a typical Spring Boot application with one application context and one `ServletContext`, they often appear to behave the same.

The difference becomes visible when multiple Spring contexts share one `ServletContext`:

- Each context has its own singleton instance.
- The application-scoped bean is associated with the shared `ServletContext`.

Two independent calls to `SpringApplication.run(...)` normally create separate web application contexts and separate embedded servlet contexts. Therefore, an application-scoped bean in each will be a different instance.

For everyday Spring Boot development, singleton is much more commonly used. Understand the different scope boundary of application scope, but there is no need to spend significant implementation time on it now.

## 9. WebSocket scope

Spring also provides WebSocket scope, which associates a bean instance with a WebSocket session.

It can be useful for state associated with an individual WebSocket connection, such as a client's live job-progress interaction.

**Priority:** Awareness for now. Explore it when implementing WebSocket-based real-time features.

## 10. Scope comparison

| Scope | Instance boundary | Learning priority |
|---|---|---|
| Singleton | Bean definition per Spring container | Must master |
| Prototype | Each request to the container for the bean | Must understand |
| Request | HTTP request | Learn in REST API module |
| Session | HTTP session | Learn in REST API module |
| Application | ServletContext | Understand the distinction |
| WebSocket | WebSocket session | Awareness |

## 11. What to remember

1. Singleton is the default scope and means one instance per bean definition per Spring container.
2. A singleton bean is shared, so avoid unsynchronized mutable instance state in services.
3. Prototype creates a new instance each time the container resolves that bean.
4. Injecting a prototype directly into a singleton does not give a fresh instance on every method call.
5. `ObjectProvider<T>` can retrieve a fresh prototype instance on demand.
6. Request scope is one instance per HTTP request.
7. Session scope is one instance per HTTP session and is shared across requests in that session.
8. Application scope is one instance per bean definition per ServletContext, not per Spring container.
9. WebSocket scope is associated with a WebSocket session.

## 12. Deferred topics

To keep this module focused on the most useful Spring fundamentals, these topics are intentionally deferred:

- Detailed Request and Session scope behavior in REST APIs.
- Session cookies, session identifiers, and authentication.
- Stateless JWT authentication versus HTTP sessions.
- Request/session-scoped bean injection into singleton services.
- WebSocket implementation.
- Java concurrency techniques for protecting shared mutable state.
