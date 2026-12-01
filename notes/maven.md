# Maven Revision Notes

These notes summarize the Maven fundamentals covered while setting up
the `job-processing-platform` Spring Boot project. They include
practical experiments, the Maven build lifecycle, and comparisons with
the Node.js/npm ecosystem.

**Deferred:** Maven profiles, deployment/publishing, and hands-on
multi-module builds will be revisited when we cover environment
configuration, CI/CD, and deployment.

------------------------------------------------------------------------

## 1. What is Maven?

Maven is a Java build automation and dependency management tool. It
helps us declare dependencies, resolve transitive dependencies, compile
code, run tests, package applications, install artifacts locally, and
deploy artifacts to remote repositories.

The main project configuration file is `pom.xml` (Project Object Model).

### Node.js comparison

  -----------------------------------------------------------------------
  Java / Maven            Node.js ecosystem       Purpose
  ----------------------- ----------------------- -----------------------
  `pom.xml`               `package.json`          Project metadata,
                                                  dependencies, and build
                                                  configuration

  Maven                   npm plus build          Dependency management;
                          scripts/tools           Maven also provides a
                                                  standardized build
                                                  lifecycle

  Local Maven repository  npm cache               Local storage/cache for
  (`~/.m2`)                                       downloaded artifacts

  Maven dependency        npm package             Library used by the
                                                  project

  Maven plugin            Build tool/task invoked Executes build
                          through scripts         operations; Maven
                                                  plugins integrate with
                                                  Maven

  Maven Wrapper (`mvnw`)  No exact built-in       Runs the Maven version
                          equivalent;             configured for the
                          conceptually            project
                          project-pinned tooling  

  `mvn dependency:tree`   `npm ls`                Inspects the dependency
                                                  graph

  Maven multi-module      npm workspaces          Organizes related
  project                                         projects in one
                                                  repository
  -----------------------------------------------------------------------

These are conceptual comparisons, not exact equivalents. Maven combines
dependency resolution with a standardized build lifecycle.

------------------------------------------------------------------------

## 2. Maven coordinates: GAV

A Maven artifact is commonly identified by:

-   **Group ID:** Organization or project namespace.
-   **Artifact ID:** Specific project or library.
-   **Version:** Artifact version.

Our project:

``` xml
<groupId>com.learning</groupId>
<artifactId>job-processing-platform</artifactId>
<version>0.0.1-SNAPSHOT</version>
```

GAV:

``` text
com.learning:job-processing-platform:0.0.1-SNAPSHOT
```

`SNAPSHOT` conventionally indicates a development version that may be
updated, rather than a fixed release.

------------------------------------------------------------------------

## 3. Maven Wrapper and Java versions

Our project uses Maven Wrapper scripts:

``` text
mvnw
mvnw.cmd
.mvn/wrapper/
```

On macOS/Linux:

``` bash
./mvnw clean compile
./mvnw -version
```

The wrapper uses the Maven version configured for the project rather
than relying on whichever Maven version is globally installed.

Our POM has:

``` xml
<properties>
    <java.version>21</java.version>
</properties>
```

This configures the Java version used by the Spring Boot parent/compiler
setup. It does **not** install JDK 21 and does not, by itself, guarantee
Maven is running on JDK 21.

Check the JDK Maven actually uses:

``` bash
./mvnw -version
```

Distinguish:

-   **JDK running Maven:** Java installation executing Maven.
-   **Compilation target/release:** Java language/API level the project
    is configured to compile against.

**Node.js analogy:** This is somewhat like distinguishing the Node.js
version executing build tools from the TypeScript `target` in
`tsconfig.json`. It is a conceptual analogy, not an exact equivalence.

------------------------------------------------------------------------

## 4. Dependencies vs plugins

### Dependencies

Dependencies are libraries that application or test code uses.

``` xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-test</artifactId>
    <scope>test</scope>
</dependency>
```

### Plugins

Plugins execute build tasks. For example, the Spring Boot Maven Plugin
provides Spring Boot-specific goals such as `spring-boot:run` and
packaging support.

  -----------------------------------------------------------------------
  Dependency                          Plugin
  ----------------------------------- -----------------------------------
  Supplies libraries/classes used by  Executes build operations
  code                                

  Usually declared under              Declared under `<build><plugins>`
  `<dependencies>`                    or `<pluginManagement>`
  -----------------------------------------------------------------------

**Node.js analogy:** Maven dependencies are broadly comparable to npm
packages. Maven plugins are more like build tools/tasks invoked through
npm scripts (compiler, bundler, test runner, etc.), not application
dependencies.

------------------------------------------------------------------------

## 5. Direct and transitive dependencies

A **direct dependency** is explicitly declared in our project's POM.

A **transitive dependency** is required by another dependency and is
brought in automatically.

Illustrative example:

``` text
Your application
└── spring-boot-starter-web       (direct)
    ├── Spring MVC                 (transitive)
    └── Embedded Tomcat            (transitive)
```

We normally do not need to declare every transitive dependency
ourselves.

A dependency can be brought in through multiple paths. Removing one path
does not remove it if another path still brings it in.

**Node.js analogy:** Similar to a package listed directly in
`package.json` versus packages installed because another package depends
on them.

------------------------------------------------------------------------

## 6. Maven dependency scopes

A dependency's **scope controls the classpaths in which Maven makes it
available**.

  -------------------------------------------------------------------------
  Scope                   Main availability       Typical use
  ----------------------- ----------------------- -------------------------
  `compile`               Main compilation, test  Normal application
                          compilation, runtime    libraries

  `runtime`               Runtime and test        Runtime
                          classpaths, not main    implementations/drivers
                          application compilation 

  `test`                  Test compilation and    JUnit, Mockito, test
                          test runtime only       libraries
  -------------------------------------------------------------------------

If scope is omitted, Maven uses `compile` by default.

### `compile`

Available to production source code, test code, and runtime.

### `runtime`: PostgreSQL JDBC experiment

We declared the PostgreSQL driver with runtime scope:

``` xml
<dependency>
    <groupId>org.postgresql</groupId>
    <artifactId>postgresql</artifactId>
    <scope>runtime</scope>
</dependency>
```

Our Java source imported only standard JDBC classes:

``` java
import java.sql.Connection;
import java.sql.DriverManager;
```

These classes belong to Java's standard library. Therefore, the
PostgreSQL driver was not needed to compile this source. We verified
that:

``` bash
./mvnw clean compile
```

succeeded.

The PostgreSQL-specific driver implementation is needed when the
application runs and connects to PostgreSQL.

If production source imports a PostgreSQL-specific class such as
`org.postgresql.ds.PGSimpleDataSource`, the driver is needed during
compilation too; `runtime` scope would not be sufficient for that code.

### `test`

Our project declares:

``` xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-test</artifactId>
    <scope>test</scope>
</dependency>
```

JUnit is needed to compile and execute test code, not production
application code.

We verified this by temporarily putting a JUnit import/annotation in
`src/main/java`. The editor reported the missing test dependency because
JUnit was not on the production compile classpath.

Changing the scope to `compile` would make JUnit available to production
code too, which is generally undesirable.

### Practical commands

``` bash
./mvnw clean compile
./mvnw test-compile
./mvnw test
```

-   `compile`: compiles production source.
-   `test-compile`: compiles test source.
-   `test`: runs tests after the required earlier lifecycle phases.

Other scopes such as `provided`, `system`, and `import` have not been
studied in depth yet.

------------------------------------------------------------------------

## 7. Dependency tree

Commands:

``` bash
./mvnw dependency:tree
./mvnw dependency:tree -Dverbose
./mvnw dependency:tree -Dincludes=org.springframework
```

Node.js comparison: `npm ls`.

The dependency tree shows how dependencies enter the project and can
show omitted nodes.

Common annotations:

-   `version managed from ...`: Maven applied a managed version.
-   `omitted for duplicate`: the same artifact was already included
    through another path.
-   `omitted for conflict with ...`: Maven selected another version for
    the resolved graph.

------------------------------------------------------------------------

## 8. Dependency version conflicts: nearest definition

Suppose two paths bring in different versions:

``` text
Your application
├── Library A
│   └── Common Library 1.0
└── Library B
    └── Another Library
        └── Common Library 2.0
```

Maven's default mediation uses the **nearest definition** rule:

1.  The version reached through the shortest dependency path wins.
2.  If competing versions are at the same depth, the first encountered
    in dependency declaration order wins.

In this example, version 1.0 is at depth 2 and version 2.0 is at depth
3, so Maven selects version 1.0.

With equal depth, Maven selects the version encountered first.

Use `./mvnw dependency:tree -Dverbose` to inspect omitted versions.

------------------------------------------------------------------------

## 9. `dependencies` vs `dependencyManagement`

These sections have different responsibilities.

### `dependencies`

Declares dependencies the project actually uses. They are added to the
project according to their scopes.

### `dependencyManagement`

Centralizes dependency metadata, especially versions. It does **not** by
itself add those dependencies to the project's classpath.

Example parent configuration:

``` xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>com.fasterxml.jackson.core</groupId>
            <artifactId>jackson-databind</artifactId>
            <version>2.18.0</version>
        </dependency>
    </dependencies>
</dependencyManagement>
```

A child/module that needs Jackson still declares it:

``` xml
<dependencies>
    <dependency>
        <groupId>com.fasterxml.jackson.core</groupId>
        <artifactId>jackson-databind</artifactId>
    </dependency>
</dependencies>
```

It receives the managed version without repeating it.

### Why use `dependencyManagement`?

It keeps dependency versions consistent across modules/projects and
avoids repeating versions in each declaration.

Important distinction:

-   Dependencies declared directly under a parent's `<dependencies>` are
    inherited by children.
-   Entries under a parent's `<dependencyManagement>` provide managed
    defaults; a child must declare a dependency to use it.

------------------------------------------------------------------------

## 10. Parent POM inheritance

A project can inherit from a parent POM even when it is a single-module
project.

A child declares its parent using `<parent>`:

``` xml
<parent>
    <groupId>com.example</groupId>
    <artifactId>company-parent</artifactId>
    <version>1.0.0</version>
    <relativePath>../pom.xml</relativePath>
</parent>
```

A parent can provide dependency management, properties, build/plugin
configuration, and dependencies declared directly under its
`<dependencies>`.

### Inheritance vs aggregation

-   **Inheritance:** A child reuses configuration from a parent POM.
-   **Aggregation:** A parent POM lists modules to build together using
    `<modules>`.

A project can use inheritance without being multi-module.

### Our Spring Boot parent hierarchy

Our project POM contains:

``` xml
<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>4.2.0</version>
    <relativePath/>
</parent>
```

The `spring-boot-starter-parent` POM itself inherits from:

``` xml
<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-dependencies</artifactId>
    <version>4.2.0</version>
</parent>
```

Hierarchy:

``` text
Our application
    |
    v
spring-boot-starter-parent
    |
    v
spring-boot-dependencies
```

Broad responsibilities:

-   `spring-boot-starter-parent`: useful Maven build defaults and plugin
    management, while inheriting dependency management.
-   `spring-boot-dependencies`: Spring Boot dependency-version
    management (the BOM).

The `dependencyManagement` section is inherited from
`spring-boot-dependencies`, one level further up the parent hierarchy.

### Why can a single-module project use a parent?

The parent is useful for shared build configuration and compatible
dependency versions. It is not only a multi-module feature.

------------------------------------------------------------------------

## 11. `relativePath`

`relativePath` controls where Maven looks on the filesystem for a parent
POM.

### Explicit relative path

``` xml
<relativePath>../pom.xml</relativePath>
```

Maven checks the specified filesystem path. This is common when a child
module inherits from a parent POM in the same repository.

### Empty relative path

``` xml
<relativePath/>
```

This disables the relative filesystem lookup. Maven resolves the parent
through its repository system.

Our Spring Boot project uses an empty relative path because its parent
is an externally published Maven artifact.

### Omitted relative path

If omitted, Maven defaults to:

``` xml
<relativePath>../pom.xml</relativePath>
```

If the local POM does not match the requested parent coordinates, Maven
proceeds to repository resolution.

### Repository resolution example

Parent coordinates:

``` text
groupId:    org.springframework.boot
artifactId: spring-boot-starter-parent
version:    4.2.0
```

Local repository path:

``` text
~/.m2/repository/
└── org/
    └── springframework/
        └── boot/
            └── spring-boot-starter-parent/
                └── 4.2.0/
                    └── spring-boot-starter-parent-4.2.0.pom
```

Maven checks the local repository and, if necessary, retrieves the POM
from a configured remote repository such as Maven Central. The same
coordinate-based layout is used for ordinary dependencies.

------------------------------------------------------------------------

## 12. Dependency exclusions

Sometimes a dependency brings in a transitive dependency that we do not
want through that particular path.

Declare an exclusion inside the dependency that introduces it:

``` xml
<dependency>
    <groupId>com.example</groupId>
    <artifactId>library-a</artifactId>
    <version>1.0.0</version>
    <exclusions>
        <exclusion>
            <groupId>com.example</groupId>
            <artifactId>library-c</artifactId>
        </exclusion>
    </exclusions>
</dependency>
```

### Exclusions are path-specific

``` text
Your application
├── Library A
│   └── Library C
└── Library B
    └── Library C
```

If Library C is excluded from Library A, it can still remain through
Library B. To remove it from the resolved graph, every path bringing it
in must be excluded (and no other dependency can bring it in).

### Practical experiment

Our PostgreSQL dependency had this transitive dependency:

``` text
org.postgresql:postgresql:42.7.14
└── org.checkerframework:checker-qual:3.55.1
```

We temporarily added:

``` xml
<dependency>
    <groupId>org.postgresql</groupId>
    <artifactId>postgresql</artifactId>
    <scope>runtime</scope>
    <exclusions>
        <exclusion>
            <groupId>org.checkerframework</groupId>
            <artifactId>checker-qual</artifactId>
        </exclusion>
    </exclusions>
</dependency>
```

Then ran:

``` bash
./mvnw dependency:tree -Dincludes=org.postgresql,org.checkerframework
```

PostgreSQL remained, while `checker-qual` no longer appeared through
that path.

**Caution:** Successful dependency resolution does not prove that
excluding a library is safe at runtime. Exclude dependencies only when
you understand why they are present and have verified that the
application still works.

------------------------------------------------------------------------

## 13. Maven build lifecycle

Maven has three built-in lifecycles:

1.  **Default lifecycle:** Builds, tests, packages, verifies, installs,
    and deploys the project.
2.  **Clean lifecycle:** Removes generated build output.
3.  **Site lifecycle:** Generates project documentation/site output.

A lifecycle contains ordered phases. When we invoke a phase, Maven
executes that phase and all preceding phases in the same lifecycle.

### Default lifecycle: important phases

  -----------------------------------------------------------------------
  Phase                               Purpose
  ----------------------------------- -----------------------------------
  `validate`                          Checks that the project is valid
                                      and required information is
                                      available

  `initialize`                        Initializes build state

  `generate-sources`                  Generates source files, if
                                      configured

  `process-resources`                 Processes/copies main resources

  `compile`                           Compiles main source code

  `process-test-resources`            Processes/copies test resources

  `test-compile`                      Compiles test source code

  `test`                              Runs unit tests

  `prepare-package`                   Performs preparation before
                                      packaging

  `package`                           Packages compiled code, for example
                                      into a JAR

  `verify`                            Runs checks on the packaged result

  `install`                           Installs the artifact into the
                                      local Maven repository

  `deploy`                            Publishes the artifact to a remote
                                      repository
  -----------------------------------------------------------------------

There are additional phases between these milestones. Maven runs
lifecycle phases in order.

### Clean lifecycle

  Phase          Purpose
  -------------- -----------------------------------------------------
  `pre-clean`    Runs work before cleaning
  `clean`        Removes generated build output (normally `target/`)
  `post-clean`   Runs work after cleaning

### Site lifecycle

  Phase           Purpose
  --------------- --------------------------------------
  `pre-site`      Runs work before site generation
  `site`          Generates project site documentation
  `post-site`     Runs work after site generation
  `site-deploy`   Publishes the generated site

### Common lifecycle commands

``` bash
# Clean generated output, then compile production source
./mvnw clean compile

# Compile test source
./mvnw test-compile

# Run tests (Maven also runs earlier required phases)
./mvnw test

# Build the JAR
./mvnw package

# Run verification checks
./mvnw verify

# Install the artifact into the local Maven repository
./mvnw install

# Publish to a configured remote repository
./mvnw deploy
```

### Example: what happens when we run `./mvnw package`?

Maven does not jump directly to packaging. It executes the preceding
phases of the default lifecycle in order.

Simplified view:

``` text
validate
   |
   v
initialize
   |
   v
process-resources
   |
   v
compile
   |
   v
process-test-resources
   |
   v
test-compile
   |
   v
test
   |
   v
prepare-package
   |
   v
package
```

The actual lifecycle includes additional phases. Configured plugins bind
goals to phases, which is how Maven performs the work.

### Lifecycle phases vs plugin goals

A **phase** is a named step in a lifecycle, such as `compile` or
`package`.

A **plugin goal** is an actual task provided by a plugin.

For example:

``` bash
./mvnw dependency:tree
```

Invokes the `tree` goal of the Maven Dependency Plugin. It is not a
default lifecycle phase.

Similarly:

``` bash
./mvnw spring-boot:run
```

Invokes the `run` goal of the Spring Boot Maven Plugin.

------------------------------------------------------------------------

## 14. Useful Maven commands

``` bash
# Maven and Java versions used by Maven
./mvnw -version

# Show dependency hierarchy
./mvnw dependency:tree

# Show omitted/verbose dependency information
./mvnw dependency:tree -Dverbose

# Filter dependency tree
./mvnw dependency:tree -Dincludes=org.springframework

# Generate effective POM after inheritance and configuration
./mvnw help:effective-pom

# Compile production code
./mvnw clean compile

# Compile tests
./mvnw test-compile

# Run tests
./mvnw test

# Package application
./mvnw package

# Run Spring Boot application
./mvnw spring-boot:run
```

### Effective POM

``` bash
./mvnw help:effective-pom
```

The effective POM shows the resulting project configuration after Maven
applies inheritance, active profiles, and other applicable model
configuration.

It is useful when a setting is not in your own `pom.xml` but is supplied
by a parent POM.

------------------------------------------------------------------------

## 15. Topics intentionally deferred

  -----------------------------------------------------------------------
  Topic                               When to revisit
  ----------------------------------- -----------------------------------
  Maven profiles                      Environment-specific configuration
                                      and deployment

  Environment-specific builds         Dev/test/prod workflows

  Packaging and executable JAR        When building and running our
  details                             application

  `mvn deploy` and publishing         CI/CD and artifact publishing

  Hands-on multi-module builds        When the platform architecture
                                      needs multiple Maven modules

  Other scopes (`provided`, `system`, When a practical use case appears
  `import`)                           
  -----------------------------------------------------------------------

------------------------------------------------------------------------

## Quick revision

-   `pom.xml` describes the Maven project.
-   GAV identifies a Maven artifact.
-   Dependencies supply libraries; plugins execute build tasks.
-   Direct dependencies are declared by the project; transitive
    dependencies are brought in by other dependencies.
-   Scope controls classpath availability.
-   `dependency:tree` inspects the dependency graph.
-   Maven uses nearest-definition mediation; if versions are equally
    near, the first encountered wins.
-   `dependencyManagement` manages dependency information and versions;
    it does not itself add those dependencies.
-   Parent POM inheritance works even in a single-module project.
-   A parent POM can itself inherit from another parent POM.
-   `relativePath` controls local filesystem lookup for a parent POM.
-   Exclusions apply to a particular dependency path.
-   Maven lifecycle phases run in order; invoking a later phase also
    runs earlier phases in that lifecycle.
-   Plugins bind goals to lifecycle phases, or goals can be invoked
    directly.

**Next learning track:** Spring Core and Spring Boot, using the
`job-processing-platform` project.
