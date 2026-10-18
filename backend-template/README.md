# backend-template

Spring Boot 4.1 · Java 25 · MongoDB 9.0 · MinIO · Maven

<!-- template:start -->
## Start a new project from this template

**With Claude Code:** run `/init-project` and pick the parts (frontend, backend, database). It creates the repos from
both templates, runs their `init.sh` scripts and verifies the result.

**By hand:**

1. Copy this folder out of [dev-templates](https://github.com/vicsantizo/dev-templates) into a new folder named after the project, and run `git init` in it.
2. Rename everything:

   ```bash
   ./init.sh com.acme orders
   ```

   This sets the group id, artifact id and package (`com.acme.orders`), moves the sources, and deletes `init.sh`
   and this section. Pass a third argument to choose the package yourself: `./init.sh com.acme order-api com.acme.order`.
   Add `--no-database` for a backend without MongoDB: it removes MongoDB from the build, config and compose file,
   along with the example feature (a MongoDB CRUD sample).
3. Delete `features/example` and its test once your first real feature exists.

<!-- template:end -->
## Run it

Needs Java 25, Docker and `unzip` (the Maven Wrapper checks the Maven zip's SHA-256; without `unzip` it fetches
the `.tar.gz` instead and the check fails).

```bash
cp .env.example .env
./mvnw spring-boot:run
```

`spring-boot:run` starts MongoDB and MinIO from `docker-compose.yml` and stops them when the app stops.
The app creates its MinIO bucket on startup.

| What | Where |
| --- | --- |
| API | http://localhost:8080/api |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI spec | http://localhost:8080/v3/api-docs |
| MinIO console | http://localhost:9001 (user and password from `.env`) |

Other ways to run:

| Command | What runs |
| --- | --- |
| `docker compose up -d` | MongoDB and MinIO only |
| `docker compose --profile full up -d --build` | MongoDB, MinIO and the backend in a container |
| `docker compose down -v` | Stops everything and wipes the data |
| `./mvnw verify` | Tests against real MongoDB and MinIO (Testcontainers) and the filesystem backend, Enforcer rules, SBOM |
| `STORAGE_TYPE=filesystem ./mvnw spring-boot:run` | The app with files on disk instead of MinIO |
| `./mvnw spotless:apply` | Formats all Java code (palantir-java-format); `verify` fails on unformatted code |

### Profiles

| Profile | Used by | What it does |
| --- | --- | --- |
| `local` (default) | `./mvnw spring-boot:run`, tests | Dev-only defaults for MongoDB, MinIO and CORS; reads `.env`; readable logs; `DEBUG` for our packages |
| `prod` | The Docker image (`SPRING_PROFILES_ACTIVE=prod`) | Everything from environment variables, nothing defaulted; JSON logs (ECS); OpenAPI and Swagger UI off unless `API_DOCS_ENABLED=true` |

Production needs at least `SPRING_MONGODB_URI`, the storage settings (`MINIO_ENDPOINT`, `MINIO_USER`, `MINIO_PASSWORD`,
`MINIO_BUCKET`, or `STORAGE_TYPE=filesystem` with its settings) and `CORS_ALLOWED_ORIGINS` if the frontend runs on
another origin. A missing MongoDB URI or storage setting stops startup. `docker compose --profile full` runs the image
with `prod` and dev values, so it behaves like a deployment.

## Conventions

### Structure

One package per feature, and inside it one sub-package per kind of file. Code moves to `shared/` only once two or
more features need it.

```
src/main/java/com/example/template/
  features/
<!-- init:database:begin -->
    example/              # sample feature; copy this shape for new ones
      controller/         # ExampleController: HTTP only, returns ApiResponse<T>
      service/            # ExampleService: business logic, throws BusinessException
      repository/         # ExampleRepository: Spring Data MongoDB
      entity/             # Example: the MongoDB document
      dto/                # CreateExampleRequest, ExampleResponse, ...: request and response records
      error/              # ExampleErrorCode: the feature's error codes
<!-- init:database:end -->
<!-- init:no-database:begin -->
    <feature>/            # one package per feature
      controller/         # HTTP only, returns ApiResponse<T>
      service/            # business logic, throws BusinessException
      dto/                # request and response records
      error/              # the feature's error codes
<!-- init:no-database:end -->
  shared/
    api/                  # ApiResponse, ApiError, PageResponse, ErrorCode, CommonErrorCode,
                          # BusinessException, GlobalExceptionHandler
    config/               # OpenAPI and CORS configuration
    storage/              # StorageService interface, StoredFile, DownloadLink, StorageErrorCode, properties
      minio/              # MinIO / S3 implementation (default), bucket setup
      filesystem/         # local-disk implementation, signed download endpoint
```

- Controllers take and return DTOs, never entities; `ExampleResponse.from(entity)` does the mapping.
- Another feature may call this feature's `service/` and use its `dto/`. It never touches `repository/` or `entity/`
  directly.
- Tests mirror the layout (`features/example/controller/ExampleControllerTest`).

### Responses and errors

Every endpoint returns `ApiResponse<T>`; lists return `ApiResponse<PageResponse<T>>`. HTTP status codes are still
set correctly.

```json
{ "success": false, "data": null, "timestamp": "2026-10-17T10:15:30Z",
  "error": { "code": "VALIDATION_ERROR", "message": "The request has invalid fields.",
             "details": [ { "field": "name", "code": "NotBlank", "message": "must not be blank" } ] } }
```

- Expected failures: throw `BusinessException(SomeErrorCode.X)` from the service. `GlobalExceptionHandler` does the rest.
- Each feature has its own `<Feature>ErrorCode` enum implementing `ErrorCode` (see `ExampleErrorCode`).
- Codes are `UPPER_SNAKE_CASE`, feature codes start with the feature name, and a released code never changes:
  the frontend translates by code. Add every new code to the frontend's `errors/en.json` and `errors/es.json`.
- `message` is English for developers and logs; users see the frontend's translation.

### CORS

The frontend dev server runs on another origin (Vite on `http://localhost:5173`), so the browser needs CORS to call
the API. Allowed origins come from `app.cors.allowed-origins`, set through `CORS_ALLOWED_ORIGINS`:

| Environment | `CORS_ALLOWED_ORIGINS` |
| --- | --- |
| Local (default) | `http://localhost:5173,http://localhost:3000` |
| Deployed, frontend on the same origin | empty: CORS off |
| Deployed, frontend on its own domain | that exact origin, e.g. `https://app.acme.com` |

Only `/api/**` is covered, origins must match exactly (no wildcards), and credentials are not allowed.
A preflight from any other origin gets a 403.

### Files

Features talk only to the `StorageService` interface: `upload`, `download`, `downloadUrl` and `delete`. The bytes
go to whichever backend is configured; the metadata (key, name, type, size) goes in the owning MongoDB document.
Keys are `<feature>/<entity id>/<uuid>`. The browser gets short-lived download links, never storage credentials.
Deleting a record deletes its file.

Pick the backend with `STORAGE_TYPE` (`app.storage.type`); nothing else changes:

| `STORAGE_TYPE` | Stores files in | Download links | Settings |
| --- | --- | --- | --- |
| `minio` (default) | MinIO, AWS S3 or any S3-compatible store | S3 presigned URLs | `app.storage.minio.*` (`MINIO_*`) |
| `filesystem` | A folder on disk (`./data/files`) | HMAC-signed links to `GET /api/storage/files` on this backend | `app.storage.filesystem.*`, `STORAGE_SIGNING_SECRET` (32+ characters) |

`filesystem` needs no Docker for storage, which suits quick local work and single-node setups. It does not share
files between instances.

To add a backend (Azure Blob, Google Cloud Storage, ...):

1. Implement `StorageService` in `shared/storage/<name>/`. Throw `BusinessException(STORAGE_FILE_NOT_FOUND)` for a
   missing file and `StorageException` for anything unexpected.
2. Register it in a `@Configuration` with `@ConditionalOnProperty(name = "app.storage.type", havingValue = "<name>")`
   (see `MinioStorageConfig`).
3. Add `<NAME>` to `StorageProperties.Type` and a settings record for it.
4. Run the attachment tests against it (see `FileSystemStorageIntegrationTest`).

### Dependencies

- Versions are exact; the Maven Enforcer bans snapshot dependencies, conflicting transitive versions and `javax.*`
  APIs, and requires Java 25.
- `.mvn/maven.config` turns on `--strict-checksums`; the wrapper pins Maven by SHA-256.
- Docker images and GitHub Actions are pinned by digest.
- Renovate opens update PRs after a 7-day waiting period; majors need approval.
<!-- init:database:begin -->
- `mongodb.version` overrides the driver to 5.13.0, because Spring Boot 4.1.1's default (5.8.1) is not tested
  with MongoDB 9.0. Remove the override once Spring Boot manages 5.12 or newer.
<!-- init:database:end -->
- MinIO SDK 9 needs `okhttp-jvm` declared explicitly (OkHttp 5's `okhttp` artifact is empty for Maven). Keep its
  version in step with the MinIO SDK.
- `./mvnw -Psecurity verify -DskipTests` runs OWASP Dependency-Check (needs `NVD_API_KEY`); CI runs it on every push.
