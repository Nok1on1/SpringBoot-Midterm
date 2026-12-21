# Midterm Project API

RESTful web service for managing books, authors and characters, with database-backed
HTTP Basic authentication, centralized JSON error handling and interactive OpenAPI
documentation.

## Tech stack

- Java 21, Spring Boot 4.2
- Spring Web MVC, Spring Data JPA, Spring Security, Bean Validation
- PostgreSQL 16 (Docker Compose provided)
- springdoc-openapi / Swagger UI
- Lombok, Maven

## Prerequisites

- JDK 21
- Maven 3.9+
- PostgreSQL 16, or Docker

## Running the application

Start PostgreSQL:

```bash
docker compose up -d
```

Run the application:

```bash
mvn spring-boot:run
```

## admin credentials
username: admin
password: admin123