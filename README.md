# SupportAPP

MOBINA Support is a Java 17 application built with Maven and Spring Boot.

## Requirements

- JDK 17

Maven is provided by the checked-in wrapper; a separate Maven installation is
not required. The first wrapper run downloads the pinned Maven distribution.

## Build and test

Run these commands from the repository root on macOS/Linux:

```shell
./mvnw --version
./mvnw clean compile
./mvnw test
./mvnw verify
```

On Windows, use `mvnw.cmd` with the same arguments.

For example, in PowerShell:

```powershell
.\mvnw.cmd --version
.\mvnw.cmd clean compile
.\mvnw.cmd test
.\mvnw.cmd verify
```

To start the application locally:

```shell
./mvnw spring-boot:run
```

The Maven project uses the standard `src/main/java`, `src/main/resources`,
`src/test/java`, and `src/test/resources` directories. Tests use JUnit 5 through
Spring Boot's test starter.
