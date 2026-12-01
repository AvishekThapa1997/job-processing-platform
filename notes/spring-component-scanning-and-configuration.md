# Spring Component Scanning and Configuration Classes

## 1. What does `@ComponentScan` do?

`@ComponentScan` tells Spring which package locations to search for
candidate components.

Spring can discover classes annotated with `@Component` and its
specialized stereotypes, such as `@Service` and `@Repository`. It can
also discover configuration classes annotated with `@Configuration`.

``` java
@ComponentScan(basePackages = "com.learning")
```

This scans `com.learning` and its descendant packages. It does not scan
sibling or parent packages.

## 2. Default component scanning in Spring Boot

`@SpringBootApplication` includes `@ComponentScan`.

By default, scanning starts from the package containing the main
application class and continues into descendant packages.

For example:

``` text
com.learning.job_processing_platform
├── JobProcessingPlatformApplication.java
├── config
│   └── AppConfig.java
├── repository
│   └── JobRepositoryImpl.java
└── service
    └── JobServiceImpl.java
```

If the main application class is in
`com.learning.job_processing_platform`, Spring's default scan covers
that package and its descendants. It does not automatically scan a
sibling package such as `com.client`.

## 3. Scanning multiple packages

You can provide multiple package names in one `@ComponentScan`:

``` java
@ComponentScan(basePackages = {
    "com.learning.job_processing_platform",
    "com.client"
})
```

You can also use multiple repeatable `@ComponentScan` annotations, but a
single annotation with multiple package names is usually easier to read.

Scanning `com.learning` already includes packages such as
`com.learning.audit`, `com.learning.notification`, and
`com.learning.job_processing_platform`. There is no need to list a
descendant package separately when its parent package is already
scanned.

## 4. `@Configuration` and component scanning

A class annotated with `@Configuration` can be discovered through
component scanning.

`@Configuration` is meta-annotated with `@Component`, which makes
configuration classes eligible for component scanning.

``` java
@Configuration
public class AppConfig {
}
```

When Spring discovers `AppConfig`, it processes the configuration class
and its configuration metadata, including `@Bean` methods and
`@ComponentScan` declarations.

### A configuration class can declare another component scan

``` java
@Configuration
@ComponentScan(basePackages = "com.package2")
public class AppConfig {
}
```

This scan is processed only if Spring first discovers `AppConfig` (or
the configuration class is explicitly registered/imported).

For example:

``` text
com
├── package1
│   ├── MainApplication.java
│   └── config
│       └── AppConfig.java
└── package2
    └── service
        └── JobService.java
```

Suppose `MainApplication` scans only `com.package1`.

1.  Spring discovers `AppConfig` within `com.package1`.
2.  Spring processes `AppConfig`.
3.  It finds `@ComponentScan("com.package2")`.
4.  Spring scans `com.package2` and discovers `JobService`.

If `AppConfig` is not discovered or otherwise registered, its
`@ComponentScan` declaration is not processed. Consequently, that scan
will not discover `JobService`. Another scan or explicit registration
could still discover it independently.

## 5. `@Component` versus `@Bean`

These are two different ways to register Spring beans.

### `@Component`

``` java
@Component
public class JobService {
}
```

The class must be discovered by component scanning (or registered
through another supported mechanism) for Spring to register it as a
bean. The annotation alone does not cause Spring to search for the
class.

### `@Bean`

``` java
@Configuration
public class AppConfig {

    @Bean
    public IRedisClient redisClient() {
        return new RedisClientImpl(6379, "localhost");
    }
}
```

Here:

1.  Spring must discover or otherwise register `AppConfig`.
2.  Spring processes its `@Bean` method.
3.  The method creates and returns a `RedisClientImpl` object.
4.  Spring registers that returned object as a bean.

The `RedisClientImpl` class itself does not need to be discovered by
component scanning in this example. The default bean name is the `@Bean`
method name: `redisClient`.

### Important distinction

Creating an object manually inside a `@Bean` method does not make it an
unmanaged object. Spring registers and manages the returned object as a
bean.

By contrast:

``` java
RedisClientImpl redisClient =
    new RedisClientImpl(6379, "localhost");
```

If this object is created in ordinary application code and is not
registered with Spring, Spring does not automatically manage it.

## 6. Applying this to the job-processing-platform project

The relevant package layout was:

``` text
src/main/java
└── com
    ├── client
    │   ├── IRedisClient.java
    │   ├── RedisClientImpl.java
    │   └── RedisTestImpl.java
    └── learning
        └── job_processing_platform
            ├── config
            │   └── AppConfig.java
            ├── repository
            ├── runners
            ├── service
            └── JobProcessingPlatformApplication.java
```

The main application class is in `com.learning.job_processing_platform`.

Therefore, default component scanning covers
`com.learning.job_processing_platform` and its descendants, but not the
sibling package `com.client`.

The Redis implementations can still be Spring beans because `AppConfig`
explicitly creates them through `@Bean` methods:

``` java
@Configuration
public class AppConfig {

    @Bean
    @Primary
    public IRedisClient getRedisClient() {
        return new RedisClientImpl(6379, "localhost");
    }

    @Bean
    public IRedisClient getRedisTestClient() {
        return new RedisTestImpl();
    }
}
```

Spring discovers `AppConfig` under the main application's default scan.
It then processes these methods and registers their returned objects.

If those `@Bean` methods were removed and the Redis implementation
classes were annotated only with `@Component`, they would not be
discovered by the current default scan because `com.client` is outside
its package boundary.

To make component scanning discover `com.client`, one option would be to
configure the scan to include both package roots:

``` java
@SpringBootApplication(scanBasePackages = {
    "com.learning.job_processing_platform",
    "com.client"
})
public class JobProcessingPlatformApplication {
    // ...
}
```

Alternatively, the package structure could be reorganized so that
`client` is inside the application's root package.

## 7. Key takeaways

-   `@ComponentScan` defines where Spring looks for component classes.
-   A scan includes the specified package and its descendants.
-   `@SpringBootApplication` provides a default component scan rooted at
    the main application class's package.
-   `@Configuration` is eligible for component scanning because it is
    meta-annotated with `@Component`.
-   A configuration class must itself be discovered or registered before
    its `@ComponentScan` declaration can be processed.
-   `@Component`, `@Service`, and `@Repository` rely on component
    discovery.
-   `@Bean` registers the object returned by a method in a
    discovered/registered configuration class; the returned object's
    class does not itself need to be component-scanned.
-   Spring can manage an object that was manually instantiated inside a
    `@Bean` method.
