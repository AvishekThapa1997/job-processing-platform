# Spring IoC Container: BeanFactory, ApplicationContext, and ConfigurableApplicationContext

## 1. The big picture

Spring's IoC container creates and manages Spring beans. It creates bean instances, resolves and injects dependencies, manages lifecycle callbacks, and exposes ways to access beans and application-level services.

```text
BeanFactory
    ↑
ApplicationContext
    ↑
ConfigurableApplicationContext
```

This is a simplified conceptual view. `ApplicationContext` inherits the `BeanFactory` contract through intermediate interfaces, rather than directly extending it.

## 2. BeanFactory

`BeanFactory` is the fundamental Spring IoC container contract. Its core responsibility is bean management and retrieval.

For example:

```java
JobService jobService = beanFactory.getBean(JobService.class);
```

In normal application code, prefer constructor injection over repeatedly looking up dependencies with `getBean()`.

`BeanFactory` is a lower-level container abstraction. It does not provide all the application-level facilities that `ApplicationContext` provides.

## 3. ApplicationContext

`ApplicationContext` is the central interface most Spring applications work with. It includes core bean-factory capabilities and adds application-level services.

### 3.1 Accessing a bean

```java
ApplicationContext context = ...;

JobService jobService = context.getBean(JobService.class);
```

This is useful for programmatic or dynamic lookup. For ordinary dependencies, constructor injection is usually better:

```java
@Component
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }
}
```

### 3.2 Reading the active environment profile

Imagine the Job Processing Platform has separate development and production configurations. You can access Spring's `Environment` through the context:

```java
@Component
public class StartupRunner implements CommandLineRunner {

    private final ApplicationContext context;

    public StartupRunner(ApplicationContext context) {
        this.context = context;
    }

    @Override
    public void run(String... args) {
        String[] profiles = context.getEnvironment().getActiveProfiles();

        System.out.println(
            "Active profiles: " + Arrays.toString(profiles)
        );
    }
}
```

The active profile can be configured in `application.yaml`:

```yaml
spring:
  profiles:
    active: dev
```

The `Environment` can also provide access to configured properties. In typical Spring applications, `@Value` or `@ConfigurationProperties` is often used to inject configuration values into application components.

### 3.3 Application events

Suppose a job is submitted. Several independent parts of the system may need to react:

- Notification component sends a notification.
- Audit component records the submission.
- Metrics component updates a counter.

The job service does not need to call all three components directly. It can publish an application event, and interested listeners can react.

Event class:

```java
public record JobSubmittedEvent(Long jobId) {}
```

Publishing the event:

```java
@Component
public class JobService {

    private final ApplicationEventPublisher eventPublisher;

    public JobService(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    public void submitJob(Long jobId) {
        // Submit or persist the job...

        eventPublisher.publishEvent(new JobSubmittedEvent(jobId));
    }
}
```

Listening for the event:

```java
@Component
public class NotificationListener {

    @EventListener
    public void onJobSubmitted(JobSubmittedEvent event) {
        System.out.println(
            "Send notification for job: " + event.jobId()
        );
    }
}
```

Other components can listen for the same event independently.

**Important:** Spring application events are an in-process mechanism. They are not a replacement for a durable message broker such as Amazon SQS, RabbitMQ, or Kafka when reliable communication across processes or services is required.

### 3.4 Resource loading

`ApplicationContext` provides resource-loading support through `getResource()`:

```java
Resource resource = context.getResource("classpath:templates/email.txt");
```

This gives the application a Spring `Resource` abstraction for accessing a resource. The location prefix determines where Spring looks.

### 3.5 Internationalization

`ApplicationContext` supports message resolution through Spring's `MessageSource` infrastructure. This can be used to resolve messages for different locales.

For now, know that this capability exists. Learn its details when you have a practical need to implement internationalized messages.

## 4. ConfigurableApplicationContext

`ConfigurableApplicationContext` extends `ApplicationContext` with additional configuration and lifecycle operations.

Spring Boot's `SpringApplication.run(...)` returns a configurable application context:

```java
ConfigurableApplicationContext context =
    SpringApplication.run(
        JobProcessingPlatformApplication.class,
        args
    );
```

### 4.1 Closing the application context

A configurable context exposes `close()`:

```java
context.close();
```

Closing the context shuts down the Spring container and triggers applicable bean destruction callbacks.

In a normal Spring Boot application, you generally do not close the context manually during ordinary startup. Spring Boot and the application runtime manage shutdown.

### 4.2 Accessing and changing active profiles

The context exposes the environment:

```java
context.getEnvironment().setActiveProfiles("dev");
```

This is an example of programmatic configuration. In normal applications, profiles are more commonly selected through configuration files, environment variables, or command-line arguments before the context is refreshed.

### 4.3 Other lifecycle and configuration operations

`ConfigurableApplicationContext` also exposes operations such as:

- `refresh()` — refreshes the application context. This is part of the container lifecycle and is not something to call casually on a running Spring Boot application.
- `registerShutdownHook()` — registers a JVM shutdown hook so the context can close when the JVM shuts down.
- `getEnvironment()` — provides access to the application's environment.
- `addBeanFactoryPostProcessor(...)` — allows a BeanFactory post-processor to be registered programmatically.

You do not need to memorize every method now. Understand the purpose of the interface and learn individual operations when you use them.

## 5. Comparison

| Interface | Main responsibility |
|---|---|
| `BeanFactory` | Fundamental bean creation and retrieval contract |
| `ApplicationContext` | Bean management plus application-level services such as events, resources, and message resolution |
| `ConfigurableApplicationContext` | Adds programmatic configuration and lifecycle controls to an application context |

## 6. What should you remember?

Focus deeply on:

- What a Spring bean is.
- How the IoC container creates and manages beans.
- Dependency injection, especially constructor injection.
- Bean registration and component scanning.
- The bean lifecycle and scopes.

Understand conceptually:

- `BeanFactory` is the foundational container contract.
- `ApplicationContext` is the application-level container interface most applications use.
- `ConfigurableApplicationContext` adds configuration and lifecycle controls.

Know that these capabilities exist, but do not spend time memorizing every API yet:

- Application events.
- Internationalization and message resolution.
- Resource loading.
- Environment and profiles.
- BeanFactory post-processors.

## 7. Mental model

- **BeanFactory:** the basic contract for working with Spring-managed beans.
- **ApplicationContext:** the container interface that adds application-level services.
- **ConfigurableApplicationContext:** the interface that additionally exposes configuration and lifecycle controls.

In everyday Spring Boot development, you will mostly rely on dependency injection and let Spring Boot manage the application context for you.
