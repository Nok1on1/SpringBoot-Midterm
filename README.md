# Midterm Project API

RESTful web service for managing books, authors and characters, with database-backed
HTTP Basic authentication, centralized JSON error handling, interactive OpenAPI
documentation, structured logging and localized responses.

## Tech stack

- Java 21, Spring Boot 4.2
- Spring Web MVC, Spring Data JPA, Spring Security, Bean Validation
- PostgreSQL 16 (Docker Compose provided); H2 for tests
- springdoc-openapi / Swagger UI
- SLF4J + Logback (Spring Boot built-in logging)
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

Run the application (default profiles: `postgres,dev`):

```bash
mvn spring-boot:run
```

Swagger UI: `http://localhost:8080/swagger-ui.html`

### Profiles

| Profile | Purpose |
|---|---|
| `postgres` | PostgreSQL datasource configuration |
| `dev` | Development logging: readable console output and DEBUG for application classes |
| `prod` | Production logging: file logs at INFO, console only at WARN+, framework noise reduced |
| `test` | H2 in-memory database and test log location |

Production example:

```bash
SPRING_PROFILES_ACTIVE=postgres,prod mvn spring-boot:run
```

Environment variables:

- `LOG_DIR` — log directory (default `logs`)
- `APP_ADMIN_USERNAME` / `APP_ADMIN_PASSWORD` — initial admin credentials
- Standard Spring Boot datasource environment variables can override the PostgreSQL profile

## Logging

Logging is configured in `src/main/resources/logback-spring.xml`:

- **Console appender** — threshold depends on profile (`INFO` in dev, `WARN` in prod).
- **File appender** — `logs/library-api.log` by default, console/file pattern includes timestamp, level, thread, `requestId` (MDC), logger and message.
- **Separate error appender** — `logs/library-api-error.log`, only `ERROR` events.
- **Rolling policy** — daily rolling with a 10 MB size limit per file, gzip compression, 30 days of history and a 1 GB total size cap.

Path and file name are configurable:

```properties
logging.file.path=${LOG_DIR:logs}
app.logging.file-name=library-api
```

Log coverage:

- **Requests** — method, path (without query string), status, duration, principal and client IP.
- **CRUD** — service-level INFO logs for create/update/delete/upload and role changes; DEBUG for reads and searches.
- **Security** — 401 authentication failures and 403 access denials at WARN, including method, path, principal/client IP and reason.
- **Exceptions** — 4xx handled errors at WARN; 5xx errors at ERROR with stack traces written to the main and error logs.

Every request receives an `X-Request-ID` response header; a safe incoming value is reused, otherwise a UUID is generated. The id is placed in the MDC and included in log lines.

**Sensitive data:** request bodies, query strings, Authorization headers, passwords, tokens and raw credentials are never logged. Passwords, password hashes and rejected validation values are excluded from all log entries.

## Localization (i18n)

The API supports:

- **Georgian (`ka`)** — default and fallback language
- **English (`en`)**

Language is resolved from the standard `Accept-Language` header. Regional tags such as
`ka-GE` and `en-US` are matched by language. Missing, malformed or unsupported languages
fall back to Georgian.

```bash
# Georgian (default)
curl http://localhost:8080/api/books/999999

# English
curl -H "Accept-Language: en" http://localhost:8080/api/books/999999

# English with Basic auth
curl -u admin:admin123 -H "Accept-Language: en" \
  -H "Content-Type: application/json" \
  -d '{"firstName":"","lastName":"","email":"invalid"}' \
  http://localhost:8080/api/authors
```

Localized content includes:

- Bean Validation messages and field errors
- Business and framework error responses (`ApiError.message`, `fieldErrors`)
- Security responses (401 authentication and 403 access denied)
- Request/validation errors such as invalid sort parameters

Message bundles use UTF-8 and live in:

- `src/main/resources/messages.properties` — Georgian default/fallback
- `src/main/resources/messages_ka.properties` — Georgian
- `src/main/resources/messages_en.properties` — English

Keys follow the groups `validation.*`, `error.*`, and `security` responses use the
`error.unauthorized`, `error.auth.bad.credentials` and `error.forbidden` keys.
To add a language, add a `messages_<locale>.properties` file, register the locale in
`ApiLocaleResolver.SUPPORTED_LOCALES`, and provide translations for all keys.

Example localized error response (`Accept-Language: en`):

```json
{
  "timestamp": "2026-12-25T19:00:00Z",
  "status": 404,
  "error": "Not Found",
  "message": "Book not found: 999999",
  "fieldErrors": null
}
```

`ApiError.error` remains the standard HTTP reason phrase; `message` and `fieldErrors` are localized.

## Testing

```bash
mvn test
```

Tests use the `test` profile (H2) and verify:

- localized validation, business, request and security responses in Georgian and English
- fallback to Georgian for unsupported languages and UTF-8 output
- message bundle key parity
- logging configuration (console, rolling file, separate error file)
- safe logging of CRUD, security and exception flows without passwords or tokens

## Admin credentials

Default credentials for local development:

```text
username: admin
password: admin123
```

Override them with `APP_ADMIN_USERNAME` and `APP_ADMIN_PASSWORD` in non-local environments.
