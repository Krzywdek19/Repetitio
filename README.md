# Repetitio

A learning materials backend being implemented as a modular Spring Boot application.

Current foundation: Java 21, Spring Boot 4.2.0, Maven Wrapper 3.10.2, PostgreSQL, Redis, JPA, Liquibase and Spring Security. Business functionality is under development.

## Development

Install JDK 21 and Docker with the Compose plugin. On Windows run `mvnw.cmd -B test-compile`; on Unix run `./mvnw -B test-compile`. Integration tests require Docker. Runtime setup and API instructions will be added alongside verified implementation.

Agent handoff documents are local and intentionally ignored. README.md is tracked. Never store credentials or private keys in source control.
