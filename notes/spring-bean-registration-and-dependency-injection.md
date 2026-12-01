# Spring Bean Registration, Dependency Injection, and Startup Runners

> Module notes for the `job-processing-platform` Spring Boot project. Future Spring topics will be documented in separate, focused Markdown files.

## 1. Spring IoC Container

The Spring IoC (Inversion of Control) container creates and manages Spring beans. A Spring bean is an object managed by the Spring container.

The container generally handles:
1. **Instantiation** — creates the object.
2. **Dependency injection** — supplies the object's required dependencies.
3. **Initialization** — runs configured initialization callbacks.
4. **Management** — keeps the bean available for other beans to use.
5. **Destruction** — runs configured destruction callbacks when the application context shuts down.

Spring manages Spring beans, so we usually do not manually create and wire application beans.

### Without Spring

```java
JobRepository repository = new MongoJobRepository();
JobService service = new JobService(repository);
```

Our code is responsible for creating the objects and connecting their dependencies.

### With Spring

```java
@Component
public class JobService {

    private final JobRepository repository;

    public JobService(JobRepository repository) {
        this.repository = repository;
    }
}
```

Spring creates and manages the bean and supplies its dependency.

**Important:** Spring manages Spring beans. It does not automatically manage every Java object created with `new`.

---

## 2. `@Component` — Registering a Bean Candidate

`@Component` marks a class as a candidate for registration as a Spring bean.

```java
@Component
public class JobService {
}
```

For Spring to register it through component scanning:
1. The class must be in a package Spring scans.
2. Spring discovers the class because it has `@Component`.
3. Spring registers its bean definition.
4. The container creates and manages the bean.

`@Component` does not itself immediately create the object. It marks the class as a component candidate; the Spring container handles registration and creation.

### Component scanning

`@SpringBootApplication` includes component scanning. By default, component scanning starts from the package containing the main application class and scans its subpackages.

For example, if the main class is in `com.learning.jobprocessing`, Spring scans packages such as:

```text
com.learning.jobprocessing.service
com.learning.jobprocessing.repository
com.learning.jobprocessing.runner
```

A class outside the scanned package hierarchy will not be discovered by this default scan unless scanning is configured differently.

### Default bean names

For a class registered with `@Component`, Spring's default bean name is generally the class's simple name with its first character lowercased.

| Class name | Default bean name |
|---|---|
| `MongoJobRepository` | `mongoJobRepository` |
| `MySqlJobRepository` | `mySqlJobRepository` |
| `JobService` | `jobService` |

You can explicitly choose a bean name:

```java
@Component("mongoRepository")
public class MongoJobRepository implements JobRepository {
}
```

The bean name is then `mongoRepository`.

---

## 3. Constructor Dependency Injection

A class can declare the dependencies it needs through its constructor.

```java
@Component
public class JobService {

    private final JobRepository repository;

    public JobService(JobRepository repository) {
        this.repository = repository;
    }
}
```

Spring sees that `JobService` requires a `JobRepository` and looks for a matching bean to inject.

### Is `@Autowired` required on the constructor?

If a class has exactly one constructor, Spring can use it for constructor injection without `@Autowired`.

Constructor injection is useful because:
- Required dependencies are explicit.
- Fields can be `final`.
- The object cannot be constructed without its required dependencies.
- It is straightforward to unit test by passing a dependency directly.

The class receiving the dependency must itself be managed by Spring for Spring to perform this injection.

---

## 4. Multiple Implementations: `@Primary` and `@Qualifier`

Suppose an interface has two Spring-managed implementations:

```java
public interface JobRepository {
    String findJob();
}
```

```java
@Component
public class MongoJobRepository implements JobRepository {

    @Override
    public String findJob() {
        return "Job found in MongoDB";
    }
}
```

```java
@Component
public class MySqlJobRepository implements JobRepository {

    @Override
    public String findJob() {
        return "Job found in MySQL";
    }
}
```

Both implementations are beans assignable to `JobRepository`.

If a service requests only `JobRepository`, Spring has two matching candidates. Without a way to choose between them, dependency resolution is ambiguous and Spring can throw `NoUniqueBeanDefinitionException`.

### 4.1 `@Primary`

`@Primary` marks a bean as the preferred candidate when multiple beans match a single-valued dependency.

```java
@Component
@Primary
public class MySqlJobRepository implements JobRepository {
    // ...
}
```

An injection point requesting `JobRepository` without a qualifier will prefer `MySqlJobRepository`.

### 4.2 `@Qualifier`

`@Qualifier` narrows the candidates at a particular injection point.

```java
@Component
public class JobService {

    private final JobRepository repository;

    public JobService(
        @Qualifier("mongoJobRepository") JobRepository repository
    ) {
        this.repository = repository;
    }
}
```

Spring selects the bean identified by the qualifier `mongoJobRepository`. This matches the default bean name generated from `MongoJobRepository`.

You can also use a custom bean name:

```java
@Component("mongoRepository")
public class MongoJobRepository implements JobRepository {
}
```

Then use:

```java
@Qualifier("mongoRepository")
```

### `@Primary` vs `@Qualifier`

| Annotation | Purpose |
|---|---|
| `@Primary` | Establishes the preferred default candidate among matching beans. |
| `@Qualifier` | Narrows the candidates for a specific injection point. |

You do **not** need both annotations in every case. A matching `@Qualifier` can resolve ambiguity without `@Primary`.

---

## 5. `CommandLineRunner` — Running Code at Startup

Spring Boot provides `CommandLineRunner` for code that should execute after the application context has been initialized.

```java
public interface CommandLineRunner {
    void run(String... args) throws Exception;
}
```

A Spring-managed bean that implements this interface has its `run()` method invoked by Spring Boot during application startup.

### Separate startup runner

A separate runner class keeps startup logic out of the main application class.

**File:** `src/main/java/com/learning/jobprocessing/runner/JobStartupRunner.java`

```java
package com.learning.jobprocessing.runner;

import com.learning.jobprocessing.service.JobService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class JobStartupRunner implements CommandLineRunner {

    private final JobService jobService;

    public JobStartupRunner(JobService jobService) {
        this.jobService = jobService;
    }

    @Override
    public void run(String... args) {
        System.out.println(jobService.findJob());
    }
}
```

The main application class can remain focused on starting Spring Boot.

**File:** `src/main/java/com/learning/jobprocessing/JobProcessingPlatformApplication.java`

```java
package com.learning.jobprocessing;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class JobProcessingPlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(JobProcessingPlatformApplication.class, args);
    }
}
```

### How does Spring Boot execute the runner?

The simplified flow is:
1. `SpringApplication.run(...)` starts the application.
2. Spring creates the application context and discovers component classes.
3. Spring creates the runner bean and injects its dependencies.
4. The application context is refreshed and startup proceeds.
5. Spring Boot finds beans implementing `CommandLineRunner`.
6. Spring Boot invokes their `run()` methods.

You do not call `JobStartupRunner.run()` yourself.

### Does Spring execute every method named `run()`?

No. A bean having a method named `run()` is not enough. Spring Boot recognizes the `CommandLineRunner` contract and invokes its `run()` method.

This class's method is **not** automatically invoked just because it is named `run()`:

```java
@Component
public class JobStartupRunner {

    public void run(String... args) {
        System.out.println("Application started");
    }
}
```

The class must implement `CommandLineRunner` for this startup callback behavior.

Spring Boot also provides `ApplicationRunner`, which serves a similar purpose but supplies parsed application arguments through `ApplicationArguments`.

---

## 6. Running the Application

Run the project from its root directory:

```bash
./mvnw spring-boot:run
```

If the runner is configured as above, its output should appear in the application logs after startup.

---

## 7. Key Takeaways

- A Spring bean is an object managed by the Spring IoC container.
- `@Component` marks a class as a candidate for component scanning and bean registration.
- Component scanning must discover the class.
- Spring creates beans and injects their dependencies.
- A single constructor does not need `@Autowired`.
- Multiple beans of the same type can make injection ambiguous.
- `@Primary` establishes a preferred default candidate.
- `@Qualifier` selects a candidate at a particular injection point.
- `CommandLineRunner` is a Spring Boot startup callback; an arbitrary method named `run()` is not automatically executed.
- Keep startup tasks in a separate runner class when that makes the application class cleaner.

## 8. Topics Not Yet Covered

These are intentionally left for their own focused notes or lessons:
- `@Bean` and `@Configuration`
- `ApplicationContext` vs `BeanFactory`
- Bean scopes
- Detailed bean lifecycle callbacks
- `ApplicationRunner` in practice
- Ordering multiple startup runners
