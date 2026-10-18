# Tech Stack

Oct 17, 2026 · @mac

## Overview

The system is a React 19 single-page app talking to a Spring Boot 4.1 API on Java 25, with MongoDB 9.0 for data and MinIO for file storage. This page holds the summary and the rules both sides share. Details live in [backend.md](backend.md) and [frontend.md](frontend.md).

The templates, these notes and the skill live in the private [dev-templates](https://github.com/vicsantizo/dev-templates) repository: `backend-template/`, `frontend-template/`, `tech-stack/` and `skills/init-project/`.

To start a new project, run `/init-project` in Claude Code and choose the parts:

| Parts | You get |
| --- | --- |
| `frontend` | The frontend repo only |
| `backend` | A backend without MongoDB (response format, CORS and file storage stay) |
| `backend,database` | A backend with MongoDB |
| `frontend,backend` | Both repos, no database |
| `frontend,backend,database` | Everything |

The skill copies the templates, runs their `init.sh` scripts, makes a first local commit in each repo and runs the tests. Pushing to GitHub is a separate step it asks about first. It reads the templates from `~/Documents/projects` unless `INIT_PROJECT_TEMPLATES` points to another folder, such as your dev-templates clone.

| Layer | Technology | Role |
| --- | --- | --- |
| Backend | Spring Boot 4.1 | REST API and business logic (Spring MVC on virtual threads) |
| Backend | Java 25 | Language and runtime (LTS) |
| Backend | Maven (`mvn`) | Build and dependency management |
| Backend | springdoc-openapi | OpenAPI spec and Swagger UI generated from the code |
| Backend | Lombok | Removes boilerplate (constructors, builders, loggers) |
| Backend | Jakarta EE APIs | Standard APIs: Bean Validation, Servlet, annotations |
| Frontend | React 19 | UI library |
| Frontend | TypeScript | Typed language for all frontend code |
| Frontend | pnpm | Package manager and workspace tooling |
| Frontend | TanStack Router | Type-safe client-side routing |
| Frontend | TanStack Query | Server state: fetching, caching, mutations |
| Frontend | axios | HTTP client for calls to the backend API |
| Frontend | Tailwind CSS | Utility-first styling |
| Frontend | shadcn/ui | Component primitives copied into the repo |
| Frontend | Vite | Dev server and production build |
| Frontend | TanStack Form | Type-safe form state |
| Frontend | Zod | Schema validation for forms and API data |
| Frontend | i18next + react-i18next | Translations and locale formatting |
| Data | MongoDB 9.0 | Primary document database |
| Storage | MinIO | S3-compatible object storage for files; default backend of the swappable StorageService interface |
| Cross-cutting | Feature-based folders | Code grouped by feature, not by layer type |
| Cross-cutting | Supply-chain restrictions | Rules on what dependencies can be installed and run |

## Project structure

Code is grouped by feature, not by technical layer. Everything one feature needs (API, logic, data access, UI) sits in one folder, so a change usually touches one place.

Rules:

- A feature imports another feature only through that feature's public entry point (`index.ts` on the frontend, its service and dto packages on the backend).
- Code moves to `shared/` or `lib/` only once two or more features need it.

## Local development

Backend and frontend live in **separate repositories**, each with its own `docker-compose.yml`. Start the backend first; the frontend reaches it from the browser at `http://localhost:8080`.

| Repo | Command | What runs |
| --- | --- | --- |
| backend | `./mvnw spring-boot:run` | The API on port 8080; MongoDB and MinIO start automatically from the backend's compose file |
| backend | `docker compose up -d` | MongoDB and MinIO only |
| backend | `docker compose --profile full up -d --build` | MongoDB, MinIO and the backend in a container |
| frontend | `docker compose up` | The Vite dev server with HMR on port 5173 |
| either | `docker compose down -v` | Stops that repo's containers and wipes their data |

Backend repo, `docker-compose.yml` (as in dev-templates' `backend-template/`):

```yaml
name: backend-template

services:
  mongodb:
    image: mongo:9.0.4@sha256:dc28ed5a9d0fc616903c3f463bb1e53b92b49f441721b91926e87d90bf957ce8
    ports: ["27017:27017"]
    environment:
      MONGO_INITDB_ROOT_USERNAME: ${MONGO_USER:-app}
      MONGO_INITDB_ROOT_PASSWORD: ${MONGO_PASSWORD:-app-dev-password}
    volumes: [mongo-data:/data/db]
    healthcheck:
      test: ["CMD", "mongosh", "--quiet", "--eval", "db.adminCommand('ping')"]
      interval: 5s
      retries: 10

  # Official minio/minio images are no longer published; this is Chainguard's free build.
  # No shell or mc inside, so no healthcheck: the backend retries until MinIO answers.
  minio:
    image: cgr.dev/chainguard/minio@sha256:709099319add48dfb44aa596a7070d3ddd8dd04d7ae881765719aec29df9e510
    command: ["server", "/data", "--console-address", ":9001"]
    ports: ["9000:9000", "9001:9001"]    # S3 API, web console
    environment:
      MINIO_ROOT_USER: ${MINIO_USER:-minio}
      MINIO_ROOT_PASSWORD: ${MINIO_PASSWORD:-minio-dev-password}
    volumes: [minio-data:/data]

  backend:
    profiles: [full]
    build: .
    ports: ["8080:8080"]
    environment:
      SPRING_MONGODB_URI: mongodb://${MONGO_USER:-app}:${MONGO_PASSWORD:-app-dev-password}@mongodb:27017/backend-template?authSource=admin
      MINIO_ENDPOINT: http://minio:9000
      MINIO_PUBLIC_ENDPOINT: http://localhost:9000   # download links must work from the browser
      MINIO_USER: ${MINIO_USER:-minio}
      MINIO_PASSWORD: ${MINIO_PASSWORD:-minio-dev-password}
      MINIO_CREATE_BUCKET: "true"
      CORS_ALLOWED_ORIGINS: http://localhost:5173,http://localhost:3000  # frontend dev server, frontend container
    depends_on:
      mongodb: { condition: service_healthy }
      minio: { condition: service_started }

volumes:
  mongo-data:
  minio-data:
```

Frontend repo, `docker-compose.yml`:

```yaml
name: frontend

# Vite dev server with HMR: the repo is bind-mounted, so saving a file on the host updates
# the browser instantly. Not a production image (that one is the repo's Dockerfile).
services:
  frontend:
    image: node:24-alpine                 # Renovate pins the digest after the 7-day wait
    working_dir: /app
    command: sh -c "corepack enable && pnpm install --frozen-lockfile && pnpm dev --host 0.0.0.0 --port 5173 --strictPort"
    ports: ["5173:5173"]                 # app and HMR websocket on the same port
    volumes:
      - .:/app                            # bind mount: host edits reach Vite immediately
      - node-modules:/app/node_modules    # Linux node_modules stay in the container, never mixed with the host's
    environment:
      VITE_API_URL: http://localhost:8080   # the backend repo's API, called from the browser

volumes:
  node-modules:
```

Rules:

- **Credentials come from `.env`.** A committed `.env.example` lists every variable with dev-only values; the real `.env` is gitignored.
- **Images are pinned** by digest, like every other dependency, and Renovate proposes updates.
- **Dockerfiles live in each app.** The backend uses a multi-stage build (Maven on a Java 25 JDK image, then a Java 25 JRE image). The frontend builds with Vite and serves the static files from nginx.
- **The frontend runs in a dev container with HMR.** The frontend repo is bind-mounted into the container, so Vite sees every save and hot-reloads the browser. `node_modules` lives in a named volume because the container needs Linux binaries (esbuild, Rollup) that differ from the host's. If changes don't show up, which happens on Windows with files outside WSL, set `server.watch.usePolling: true` in `vite.config.ts`.
- **CORS for local development.** The backend allows the origins in `CORS_ALLOWED_ORIGINS` (`app.cors.allowed-origins`). Locally that is `http://localhost:5173`; an empty value turns CORS off.
- **Spring Boot can start the compose file itself.** With the `spring-boot-docker-compose` dependency (dev only), `./mvnw spring-boot:run` brings MongoDB and MinIO up automatically.
- **MinIO images:** The official minio/minio images are gone from Docker Hub and Quay (checked 2026-10-17). We use Chainguard's free build, cgr.dev/chainguard/minio, pulled from its latest tag and pinned by digest, so the version only changes when Renovate proposes it.

## API contract between the repos

With two repos, a backend change can break the frontend without either repo's CI noticing. These rules keep them in step.

- **The OpenAPI spec is the contract.** The backend serves it at `/v3/api-docs`, and its CI should save it (not in the template yet) as `openapi.json` with each release. The frontend commits a snapshot (openapi/openapi.json, refreshed with pnpm api:pull) and generates its TypeScript types from it with openapi-typescript (`pnpm api:generate`). Locally it reads `http://localhost:8080/v3/api-docs`; frontend CI fails when the generated types don't match the snapshot.
- **Backend changes are additive.** Adding endpoints, fields and error codes is safe. Removing or renaming a field, endpoint or error code needs a new endpoint version or a coordinated release of both repos.
- **Error codes cross the boundary.** Every new backend error code gets keys in the frontend's `errors/en.json` and `errors/es.json`; the backend PR links the frontend PR that adds them.
- **Deploy order.** The backend ships first, and the frontend follows once the endpoints it needs are live.

## Supply-chain security

No dependency gets installed or run unless it is pinned, locked and allowed. The rules below are the proposed baseline. Confirm or adjust them as a team. Rules specific to Maven and pnpm are in [backend.md](backend.md) and [frontend.md](frontend.md).

| Rule | How |
| --- | --- |
| Known-vulnerability scanning | OWASP Dependency-Check or similar on every CI run |
| Controlled updates | Renovate or Dependabot opens PRs; a person reviews each dependency change |
| Bill of materials | Generate an SBOM (CycloneDX) per release |

Decisions:

- **No internal registry for now.** Packages come straight from the npm registry and Maven Central. The lockfile, checksums and cooldown carry the protection. Add a proxy such as Nexus once the team or the number of services grows.
- **Cooldown: 7 days for new versions.** Most malicious releases are caught and pulled within days. Renovate uses the same 7-day `minimumReleaseAge` for both npm and Maven. Urgent security fixes can skip it via `minimumReleaseAgeExclude`, with a reviewer's sign-off.
