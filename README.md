# SupportAPP

MOBINA Support is a Java 17 application built with Maven and Spring Boot.

## Requirements

- JDK 17
- Apache Maven 3.6.3 or newer

## Build and test

Run these commands from the repository root:

```shell
mvn clean compile
mvn test
mvn verify
```

To start the application locally:

```shell
mvn spring-boot:run
```

The Maven project uses the standard `src/main/java`, `src/main/resources`,
`src/test/java`, and `src/test/resources` directories. Tests use JUnit 5 through
Spring Boot's test starter.
