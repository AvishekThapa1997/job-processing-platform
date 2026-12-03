# Spring Bean Lifecycle

## 1. What is the bean lifecycle?

A Spring bean is an object managed by the Spring IoC container. Spring does more than create the object: it resolves and injects dependencies, invokes lifecycle callbacks, makes the bean available to the application, and performs destruction callbacks when the application context shuts down normally.

For our Job Processing Platform, imagine a `JobService` that depends on a `JobRepository` and needs to initialize resources before handling jobs.

## 2. The high-level lifecycle

A useful simplified model is:

```text
Resolve constructor dependencies
        |
Instantiate the bean
        |
Complete dependency injection
        |
BeanPostProcessor: before initialization
        |
Initialization callbacks
        |
BeanPostProcessor: after initialization
        |
Bean ready for normal use
        |
Application context shuts down
        |
Destruction callbacks
```

**Important:** With constructor injection, Spring must resolve the constructor dependencies before it can invoke the dependent bean's constructor. The dependency is passed into the constructor, and the object is constructed with that dependency.

Dependency resolution does not always mean creating a new object. If the required singleton bean already exists, Spring can reuse that instance.

## 3. Initialization with `@PostConstruct`

`@PostConstruct` marks an instance method that Spring invokes after dependency injection has completed and before the bean is made available for normal use.

Example:

**File:** `src/main/java/com/learning/job_processing_platform/service/JobServiceImpl.java`

```java
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

@Component
public class JobServiceImpl {

    private final JobRepository jobRepository;

    public JobServiceImpl(JobRepository jobRepository) {
        this.jobRepository = jobRepository;
        System.out.println("Constructor executed");
    }

    @PostConstruct
    public void initialize() {
        System.out.println("JobService initialized");
        // The injected jobRepository can be used here.
    }
}
```

Typical order for this example:

1. Spring resolves `JobRepository`.
2. Spring invokes the `JobServiceImpl` constructor with that dependency.
3. The constructor assigns the dependency to the field.
4. Spring invokes `initialize()`.
5. The bean becomes available for normal use.

Use `@PostConstruct` for initialization that needs injected dependencies, such as validating configuration or preparing bean-owned resources.

Import the annotation from `jakarta.annotation.PostConstruct` in modern Spring applications.

## 4. `BeanPostProcessor`

`BeanPostProcessor` is a Spring extension point that lets code intercept bean instances around the initialization callbacks.

Its two important methods are:

```java
public interface BeanPostProcessor {

    default Object postProcessBeforeInitialization(
            Object bean, String beanName) {
        return bean;
    }

    default Object postProcessAfterInitialization(
            Object bean, String beanName) {
        return bean;
    }
}
```

- `postProcessBeforeInitialization()` runs before the bean's initialization callbacks.
- `postProcessAfterInitialization()` runs after the bean's initialization callbacks.

For the lifecycle callbacks covered here, the simplified order is:

```text
Dependency injection
        |
postProcessBeforeInitialization()
        |
@PostConstruct
        |
postProcessAfterInitialization()
        |
Bean ready for normal use
```

A post-processor can return the original bean or a different object. Spring uses this extension point for framework features, including proxy-based behavior. The proxy internals will be covered later with Spring AOP; they do not need to be mastered in this module.

## 5. `InitializingBean` and `afterPropertiesSet()`

`InitializingBean` is a Spring interface with one initialization callback:

```java
public interface InitializingBean {
    void afterPropertiesSet() throws Exception;
}
```

A bean that implements this interface receives a call to `afterPropertiesSet()` after its properties/dependencies have been set.

Example:

```java
@Component
public class JobServiceImpl implements InitializingBean {

    @Override
    public void afterPropertiesSet() {
        System.out.println("InitializingBean callback executed");
    }
}
```

### How important is it?

Know what it does and recognize it in code or interviews. It is not necessary to make it your default approach for application initialization.

For application classes, prefer `@PostConstruct` in most cases. Implementing `InitializingBean` couples the class directly to Spring's interface.

## 6. Destruction with `@PreDestroy`

`@PreDestroy` marks a method Spring invokes when the application context is shutting down normally, before the bean is destroyed.

Example:

```java
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

@Component
public class JobWorker {

    @PreDestroy
    public void cleanup() {
        System.out.println("Stopping worker and releasing resources");
    }
}
```

Possible cleanup responsibilities include:

- Stopping a worker or scheduled task.
- Shutting down an executor owned by the bean.
- Closing manually managed resources.
- Releasing resources owned by the bean.

For a background worker, graceful shutdown may require more than immediately stopping it:

1. Stop accepting new work.
2. Allow in-progress work to finish within a configured timeout.
3. Close connections and release resources.
4. Complete application shutdown.

Graceful worker shutdown will be explored further when we cover background processing and production engineering.

**Limitation:** Do not assume `@PreDestroy` will run if the JVM is forcibly terminated or the process crashes. It is intended for an orderly Spring context shutdown.

## 7. Custom initialization and destruction methods with `@Bean`

Sometimes we register a third-party class as a Spring bean. We cannot edit that class to add `@PostConstruct` or `@PreDestroy`.

In that case, specify lifecycle methods in the `@Bean` declaration.

Imagine a third-party Redis client:

```java
public class RedisClient {

    public void connect() {
        System.out.println("Connecting to Redis...");
    }

    public void disconnect() {
        System.out.println("Disconnecting from Redis...");
    }
}
```

Register it using a configuration class:

**File:** `src/main/java/com/learning/job_processing_platform/config/AppConfig.java`

```java
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    @Bean(
        initMethod = "connect",
        destroyMethod = "disconnect"
    )
    public RedisClient redisClient() {
        return new RedisClient();
    }
}
```

Spring invokes:

- `connect()` during bean initialization.
- `disconnect()` during bean destruction.

This is useful for third-party objects or objects whose construction and configuration are controlled through a `@Bean` method.

## 8. Initialization and destruction options at a glance

| Mechanism | Purpose | Priority for our learning |
|---|---|---|
| `@PostConstruct` | Initialization after dependency injection | Must know and use |
| `@PreDestroy` | Cleanup during normal context shutdown | Must know and use |
| `BeanPostProcessor` | Intercept beans before and after initialization callbacks | Understand the role and ordering |
| `InitializingBean.afterPropertiesSet()` | Spring interface-based initialization callback | Know what it does; usually prefer `@PostConstruct` |
| `@Bean(initMethod, destroyMethod)` | Configure lifecycle methods for a bean registered with `@Bean` | Must understand; useful for third-party objects |

## 9. What to remember

1. Constructor dependencies must be resolved before Spring can invoke the dependent bean's constructor.
2. `@PostConstruct` runs after dependency injection.
3. `BeanPostProcessor` has before- and after-initialization hooks.
4. `InitializingBean.afterPropertiesSet()` is another initialization callback, but `@PostConstruct` is generally preferable for application classes.
5. `@PreDestroy` is used for cleanup during normal context shutdown.
6. `@Bean(initMethod = ..., destroyMethod = ...)` is useful when lifecycle methods belong to a third-party class that we cannot annotate.
7. A Spring bean's destruction callback is not a guarantee that cleanup will run after a forced process termination.

## 10. Scope of this module

We are focusing on the lifecycle concepts that are useful for day-to-day Spring development and interviews. Advanced post-processor behavior, proxy creation, and AOP internals are intentionally deferred to the Spring AOP module.
