---
name: init-project
description: Start a new project from the team's backend and frontend templates (Spring Boot 4.1 + Java 25 + MongoDB + MinIO; React 19 + TanStack + Tailwind + shadcn/ui + i18n en/es). Use when the user wants to create, scaffold, bootstrap or initialize a new project, service, API or web app, and lets them pick the parts — frontend, backend, database — in any valid combination.
---

# init-project

Creates new repositories from the team templates and wires them together. Backend and frontend are separate repos.

| Part | Template | What it adds |
| --- | --- | --- |
| `backend` | `backend-template` | Spring Boot 4.1 API: ApiResponse/error codes, CORS, swappable file storage (MinIO or filesystem), local/prod profiles, Spotless, Testcontainers, Docker, CI |
| `database` | (part of the backend) | MongoDB 9.0 and the example CRUD feature. Without it, the backend has no MongoDB at all |
| `frontend` | `frontend-template` | React 19 SPA: TanStack Router/Query/Form, Zod, axios client for ApiResponse, generated API types, i18n en/es, HMR dev container, CI |

Valid combinations: `frontend` · `backend` · `backend,database` · `frontend,backend` · `frontend,backend,database`.
`database` without `backend` is invalid: the frontend never talks to MongoDB. The frontend's example page uses the
backend's MongoDB example API, so it is kept only when the project has a database.

## Steps

1. **Gather the inputs.** Take what the user already said; ask for the rest in one AskUserQuestion call:
   - **Project name** — lowercase with dashes (`orders`). Repos default to `<name>-api` and `<name>-web`.
   - **Parts** — which of frontend, backend, database (offer the combinations above; default all three).
   - **Java group id** — only with backend (`com.acme`). The package defaults to `<group>.<name without dashes>`.
   - **Destination folder** — where the repos go. Default: the current working directory if it isn't one of the
     templates; otherwise ask. Never create the repos inside a template folder.

2. **Check the templates exist.** They live in `~/Documents/projects/backend-template` and
   `~/Documents/projects/frontend-template` unless `INIT_PROJECT_TEMPLATES` points elsewhere (for example a clone of the
   dev-templates repository, which holds both). If one is missing, say
   so and stop.

3. **Create the repos** with the bundled script (it copies the templates, runs each template's `init.sh` with the
   right options, and makes a first local git commit — nothing is pushed):

   ```bash
   ~/.claude/skills/init-project/scripts/init-project.sh --name orders --parts frontend,backend,database --group com.acme --dest ~/code
   ```

   Options: `--package`, `--backend-name`, `--frontend-name`, `--templates`, `--no-git`. `--help` prints them all.

4. **Verify what was created**, and report failures with their output:
   - Frontend: `pnpm install --frozen-lockfile && pnpm check && pnpm build` in the new folder. pnpm 12 is needed
     (`npm install --global pnpm@12.12.0`; Node 24's Corepack can't start it). If pnpm isn't installed, use
     `npx --yes pnpm@12.12.0 <command>`.
   - Backend: `./mvnw verify` when `java -version` reports 25. Without Java 25, run it in Docker with Testcontainers
     reaching the host's Docker:

     ```bash
     docker run --rm -v "$PWD":/src -v init-project-m2:/root/.m2 -v /var/run/docker.sock:/var/run/docker.sock -e TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal -w /src maven:3.9-eclipse-temurin-25 mvn -B verify
     ```

     If Docker isn't running either, skip this step and say the backend wasn't verified.

5. **Publishing to GitHub is a separate, confirmed step.** Creating remote repositories is outward-facing: ask
   first, and only push when the user says yes. With the GitHub CLI: `gh repo create <owner>/<repo> --private
   --source . --push` in each folder. Without `gh`, tell the user to create the empty repos and give the
   `git remote add origin … && git push -u origin main` commands.

6. **Report** in a few lines: what was created and where, which parts, verification results, and the next commands
   the script printed. When both frontend and backend exist, remind the user to refresh the frontend's API types from
   the new backend once it runs (`pnpm api:pull && pnpm api:generate`), since the frontend ships with the template's
   spec.

## Notes

- The templates' `init.sh` scripts can also be run by hand: backend `./init.sh [--no-database] <group> <artifact>
  [package]`, frontend `./init.sh [--no-example] <name>`.
- Each template documents its conventions in its README: feature folder layout, error codes, translations,
  supply-chain rules (7-day release age, pinned digests, no unreviewed install scripts).
- If the user wants a combination the templates don't cover (e.g. backend without file storage), create the closest
  one and list what to remove by hand; don't edit the templates themselves unless asked.
