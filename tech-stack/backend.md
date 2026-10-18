# Backend

## New backend project

Every backend starts from `backend-template/` in the private [dev-templates](https://github.com/vicsantizo/dev-templates) repository, not Spring Initializr. It already holds everything in this document.

With Claude Code, `/init-project` does all of the steps below: you pick the parts (frontend, backend, database) and it creates and verifies the repos. By hand:

1. Clone dev-templates once (`git clone git@github-vicsantizo:vicsantizo/dev-templates.git` on this Mac), copy the template to a folder named after the project with `cp -R dev-templates/backend-template orders-api`, and run `git init` in it.
2. Run `./init.sh com.acme orders`. It sets the group id, artifact id and package (`com.acme.orders`), moves the sources, names the database and bucket after the project, and deletes itself. Add --no-database for a backend without MongoDB; that also removes the example feature.
3. Run `cp .env.example .env`, then `./mvnw spring-boot:run`. Swagger UI is at `http://localhost:8080/swagger-ui.html`.
4. Delete `features/example` once the first real feature exists.

| Included | What it is |
| --- | --- |
| `pom.xml` | Spring Boot 4.1.1, Java 25, springdoc, Lombok, validation, Spring Data MongoDB, MinIO SDK 9; `mongodb.version` override; Enforcer rules; SBOM |
| `shared/api` | `ApiResponse`, `ApiError`, `PageResponse`, `ErrorCode`, `CommonErrorCode`, `BusinessException`, `GlobalExceptionHandler` |
| `shared/storage` | `StorageService` interface with two implementations, MinIO/S3 (default) and local filesystem, picked by `app.storage.type` |
| shared/config | OpenAPI info, MinIO client, and CORS for /api/\*\* from the origins in app.cors.allowed-origins (CORS\_ALLOWED\_ORIGINS; defaults to http://localhost:5173 and :3000, empty turns it off) |
| `features/example` | A sample feature with CRUD, pagination, its own error codes and a file stored in MinIO |
| Tests | 27 tests: integration tests against real MongoDB 9.0.4 and MinIO (Testcontainers), the filesystem storage backend, and CORS |
| Local and CI | `docker-compose.yml`, `.env.example`, `Dockerfile`, GitHub Actions CI, Renovate config |
| Profiles | local (default for spring-boot:run and tests): dev defaults and .env. prod (set by the Docker image): everything from environment variables, JSON logs (ECS), API docs off unless API_DOCS_ENABLED=true; a missing MongoDB URI or storage setting stops startup |
| Formatting | Spotless with palantir-java-format (4 spaces, 120 columns): ./mvnw spotless:apply fixes, ./mvnw verify and CI fail on unformatted code; .editorconfig for editors |
| API contract | Fields always present in a response are marked @NotNull, so the OpenAPI spec lists them as required and the frontend's generated types aren't all optional |

Two gotchas the template already handles:

- **OkHttp for MinIO.** MinIO SDK 9 uses OkHttp 5, whose `okhttp` artifact is empty for Maven builds. The template excludes it and declares `okhttp-jvm` 5.3.2, which must stay in step with the MinIO SDK.
- **Wrapper and unzip.** The Maven Wrapper checks Maven's SHA-256, but on machines without `unzip` it fetches the `.tar.gz` instead and the check fails. Install `unzip` (macOS and GitHub runners have it).

## Stack

The API is a Spring Boot 4.1 application written in Java 25 and built with Maven.

- **Java 25.** The current long-term-support release. Modern language features such as records, pattern matching and virtual threads are available.
- **Spring Boot.** Version 4.1. Provides the web layer, configuration and validation. MongoDB and MinIO are reached through Spring Data MongoDB and the MinIO Java SDK (or any S3-compatible client).
- **Maven.** Builds, tests and packages the app. Use the Maven Wrapper (`./mvnw`) so every developer and CI job runs the same Maven version.

Every Spring Boot project includes these by default:

| Dependency | Use | Convention |
| --- | --- | --- |
| springdoc-openapi | Generates the OpenAPI spec (`/v3/api-docs`) and Swagger UI (`/swagger-ui.html`) from controllers | Use the springdoc release line for Spring Boot 4.x; the spec is the contract the frontend builds against |
| Lombok | Constructors, builders, getters and loggers via annotations | `@RequiredArgsConstructor` for injection, `@Slf4j` for logging; prefer Java records for DTOs; configure it as an annotation processor in the compiler plugin and pick a release that supports Java 25 |
| Jakarta EE APIs | Bean Validation (`jakarta.validation`), Servlet and common annotations | Always `jakarta.*` imports, never `javax.*`; validate request bodies with `@Valid` plus constraints like `@NotBlank` (via `spring-boot-starter-validation`) |

Decisions:

- **Web stack: Spring MVC on virtual threads, not WebFlux.** Code stays plain blocking Java, Spring Data MongoDB and the MinIO SDK work as is, and virtual threads handle high concurrency without reactive types.
- **Authentication: none for now.** Add Spring Security when it is needed.

## API responses and error codes

Every endpoint returns the same generic envelope, `ApiResponse<T>`. On failure it carries a stable error code plus a description message. HTTP status codes are still set correctly (200, 201, 400, 404, 409, 500); the envelope adds detail, it does not replace them.

```java
public record ApiResponse<T>(boolean success, T data, ApiError error, Instant timestamp) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, null, Instant.now());
    }

    public static <T> ApiResponse<T> fail(ApiError error) {
        return new ApiResponse<>(false, null, error, Instant.now());
    }
}

public record ApiError(String code, String message, List<FieldViolation> details) {}

public record FieldViolation(String field, String code, String message) {}

public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {}
```

Error codes are enums that implement one interface. Each feature owns its own enum, and shared codes live in `CommonErrorCode`:

```java
public interface ErrorCode {
    String name();          // the code itself, e.g. ORDER_NOT_FOUND
    HttpStatus status();
    String message();       // default English description
}

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum OrderErrorCode implements ErrorCode {
    ORDER_NOT_FOUND(HttpStatus.NOT_FOUND, "The order does not exist."),
    ORDER_ALREADY_PAID(HttpStatus.CONFLICT, "The order has already been paid.");

    private final HttpStatus status;
    private final String message;
}
```

Services throw `BusinessException(ErrorCode)`. A single `@RestControllerAdvice` (`GlobalExceptionHandler`) turns every exception into an `ApiResponse` with the right status.

Success and error, side by side:

```json
{ "success": true, "data": { "id": "6710a1", "status": "PAID" }, "error": null, "timestamp": "2026-10-17T10:15:30Z" }

{ "success": false, "data": null, "timestamp": "2026-10-17T10:15:30Z",
  "error": { "code": "VALIDATION_ERROR", "message": "The request has invalid fields.",
             "details": [ { "field": "email", "code": "NotBlank", "message": "must not be blank" } ] } }
```

Common codes:

| Code | HTTP status | When |
| --- | --- | --- |
| `VALIDATION_ERROR` | 400 | Bean Validation failed; `details` lists each field |
| `BAD_REQUEST` | 400 | Malformed body or parameters |
| `NOT_FOUND` | 404 | Route or resource does not exist |
| `CONFLICT` | 409 | Request clashes with the current state |
| `PAYLOAD_TOO_LARGE` | 413 | Upload exceeds the size limit |
| `INTERNAL_ERROR` | 500 | Any unexpected exception; generic message, no stack trace |

Rules:

- Codes are `UPPER_SNAKE_CASE`. Feature codes start with the feature name (`ORDER_`, `USER_`); common codes have no prefix.
- A released code never changes meaning or name. The frontend translates by code.
- `message` is a plain English description for developers, logs and as a fallback. User-facing text comes from the frontend's translations.
- Lists return `ApiResponse<PageResponse<T>>`.

## Data and storage

Structured data goes in MongoDB and files go in MinIO. Only the backend talks to either one.

- **MongoDB.** Version 9.0. The primary database, accessed through Spring Data MongoDB repositories. Each feature owns its own collections.
- **MinIO.** S3-compatible object storage for uploads and generated files. MongoDB keeps the file metadata (owner, bucket, object key, content type, size). The binary itself lives in MinIO.
- **File access.** The browser never gets MinIO credentials. The backend either streams files or hands out short-lived presigned URLs.

Because MinIO speaks the S3 API, it can later be swapped for AWS S3 or another S3-compatible store without code changes.

Storage sits behind one interface, `StorageService` (`upload`, `download`, `downloadUrl`, `delete`), so features never import MinIO. `app.storage.type` (`STORAGE_TYPE`) picks the implementation; feature code does not change.

| `STORAGE_TYPE` | Stores files in | Download links |
| --- | --- | --- |
| `minio` (default) | MinIO, AWS S3 or any S3-compatible store | S3 presigned URLs |
| `filesystem` | A folder on the backend's disk (`./data/files`) | HMAC-signed links to `GET /api/storage/files` on the backend; needs `STORAGE_SIGNING_SECRET` (32+ characters) |

Links from either backend expire after `app.storage.download-url-expiry` (15 minutes). A new backend, such as Azure Blob or Google Cloud Storage, is one class implementing `StorageService` plus a `@Configuration` switched on by its type name. `filesystem` suits local work without Docker and single-node setups, but it doesn't share files between instances.

Decisions:

- **Migrations: Flamingock.** The successor to Mongock, which is deprecated. Changes live in the code and run at startup, so indexes and data changes are versioned with the app. Its Spring Boot 4.1 support isn't confirmed yet; check it when adding it.
- **Buckets: one private bucket per environment** (e.g. `app-files-dev`, `app-files-prod`). Object keys follow the feature structure: `<feature>/<entity id>/<uuid>`.
- **Retention: a file lives as long as the record that owns it.** Deleting the record deletes the object and its metadata. A MinIO lifecycle rule clears incomplete uploads after 7 days.
- **MongoDB driver: override to 5.12 or newer.** Spring Boot 4.1.1 manages Java driver 5.8.1, which MongoDB does not list as tested with MongoDB 9.0. Drivers 5.12 and later are fully compatible. Set `<mongodb.version>5.13.0</mongodb.version>` in the `pom.xml` properties, and remove the override once Spring Boot manages 5.12 or newer itself.

Sources, checked 2026-10-17: [Spring Boot 4.1.1 dependency versions](https://docs.spring.io/spring-boot/appendix/dependency-versions/coordinates.html), [MongoDB driver compatibility](https://www.mongodb.com/docs/drivers/compatibility/), [MongoDB 9.0 release notes](https://www.mongodb.com/docs/manual/release-notes/9.0/), [Flamingock](https://github.com/flamingock/flamingock-java).

## Project structure

One package per feature, and inside it one sub-package per kind of file.

```
src/main/java/com/example/app/
  features/
    orders/
      controller/   # OrderController: HTTP only, returns ApiResponse<T>
      service/      # OrderService: business logic, throws BusinessException
      repository/   # OrderRepository: Spring Data MongoDB
      entity/       # Order: the MongoDB document
      dto/          # CreateOrderRequest, OrderResponse: request and response records
      error/        # OrderErrorCode: the feature's error codes
    users/
      ...
  shared/
    api/            # ApiResponse, ApiError, PageResponse, ErrorCode, CommonErrorCode,
                    # BusinessException, GlobalExceptionHandler
    config/         # OpenAPI and CORS configuration
    storage/        # StorageService interface; minio/ and filesystem/ implementations
```

- Controllers take and return DTOs, never entities.
- Another feature may call this feature's `service/` and use its `dto/`, but never touches its `repository/` or `entity/` directly.
- Tests mirror the layout, e.g. `features/orders/controller/OrderControllerTest`.

Code moves to `shared/` only once two or more features need it.

## Supply chain

Maven dependencies are pinned and verified. The rules shared with the frontend (scanning, updates, SBOM, cooldown) are in [overview.md](overview.md).

| Rule | How |
| --- | --- |
| Pinned, release-only versions | Maven Enforcer: `requireReleaseDeps`, `bannedDependencies`, `dependencyConvergence` |
| Verified downloads | Build with `--strict-checksums`; resolve from Maven Central directly |
| Same Maven everywhere | Maven Wrapper (`./mvnw`) committed to the repo |
| Maven itself is pinned | Wrapper downloads Maven 3.9.16 and checks it against distributionSha256Sum; --strict-checksums lives in .mvn/maven.config |
| Images and Actions pinned | Docker images and GitHub Actions referenced by digest or commit SHA |
