# frontend-template

React 19 · TypeScript · Vite · TanStack Router, Query and Form · Tailwind CSS · shadcn/ui · i18next (en, es) · pnpm

<!-- template:start -->

## Start a new project from this template

**With Claude Code:** run `/init-project` and pick the parts (frontend, backend, database). It creates the repos from
both templates, runs their `init.sh` scripts and verifies the result.

**By hand:**

1. Copy this folder out of [dev-templates](https://github.com/vicsantizo/dev-templates) into a new folder named after the project, and run `git init` in it.
2. Rename it:

   ```bash
   ./init.sh orders-web
   ```

   This renames the package, page title and compose project, and deletes `init.sh` and this section. Add
   `--no-example` to also remove the example feature, which calls the backend template's MongoDB example API; use it
   when the backend has no database, or for a frontend without that backend.

3. Delete `features/example` and `routes/examples.tsx` once your first real feature exists.

<!-- template:end -->

## Run it

The backend (separate repo) must be running on `http://localhost:8080`: `./mvnw spring-boot:run` or
`docker compose --profile full up -d` there.

**In Docker, with HMR** (needs only Docker):

```bash
cp .env.example .env
docker compose up
```

Open http://localhost:5173. The repo is bind-mounted into the container, so every save hot-reloads the browser.
`node_modules` lives in a Docker volume because the container needs Linux binaries. If saves don't reach the
container (Windows with files outside WSL), add `server: { watch: { usePolling: true } }` to `vite.config.ts`.

**On your machine** (needs Node 24 and pnpm 12):

```bash
npm install --global pnpm@12.12.0   # Node 24's Corepack can't start pnpm 12's native binary
cp .env.example .env
pnpm install
pnpm dev
```

| Command                                       | What it does                                                                                  |
| --------------------------------------------- | --------------------------------------------------------------------------------------------- |
| `pnpm dev`                                    | Vite dev server with HMR on :5173                                                             |
| `pnpm build`                                  | Typecheck, then a production build in `dist/`                                                 |
| `pnpm check`                                  | Typecheck, lint, format check, translation parity, unit tests (what CI runs)                  |
| `pnpm format`                                 | Format everything with Prettier                                                               |
| `pnpm api:pull`                               | Save the running backend's OpenAPI spec to `openapi/openapi.json` (`OPENAPI_URL` to override) |
| `pnpm api:generate`                           | Regenerate `src/lib/api/schema.d.ts` from that spec with openapi-typescript                   |
| `docker compose --profile preview up --build` | The production nginx image on :3000                                                           |

## Conventions

### Structure

One folder per feature. Routes stay thin: they read URL state and render a feature's component.

```
src/
  features/
    example/              # sample feature; copy this shape for new ones
      api/                # example-api.ts (axios calls, generated types), queries.ts (TanStack Query hooks)
      components/         # ExamplesPage, CreateExampleForm, ...
      locales/            # en.json, es.json: the feature's own i18n namespace, named after the folder
      schemas.ts          # Zod schemas for forms
      index.ts            # public exports; other code imports only from here
  routes/                 # TanStack Router file routes (__root.tsx, index.tsx, examples.tsx)
  components/ui/          # shadcn/ui components (owned by us; add more with `pnpm dlx shadcn@<version> add`)
  i18n/                   # i18next setup, typed keys, common and errors namespaces
  lib/                    # api-client.ts (axios + envelope), api/schema.d.ts (generated), utils.ts
```

- Server data lives in TanStack Query, URL state in the router (`?page=`), only local UI state in React state.
- Components never call axios directly; they use the feature's query and mutation hooks.

### API types

The backend's OpenAPI spec is the contract. `openapi/openapi.json` is a committed snapshot, and
`src/lib/api/schema.d.ts` is generated from it, so the build never needs a running backend.

1. Backend change lands → `pnpm api:pull` (backend running) → `pnpm api:generate`.
2. Fix any type errors, and commit the spec and the generated file together.

CI regenerates the types and fails when `schema.d.ts` doesn't match the committed spec.

The axios instance in `lib/api-client.ts` unwraps the backend's `ApiResponse<T>` envelope, so hooks get the payload.
Every failure becomes `ApiRequestError` with the backend's `code`; `NETWORK_ERROR` means the backend couldn't be
reached.

### Translations (en, es)

- No literal text in JSX: the `i18next/no-literal-string` lint rule fails the build.
- Shared text goes in `src/i18n/locales/<lang>/common.json`, a feature's text in `features/<feature>/locales/<lang>.json`.
- Keys are typed from the English files: register each new feature namespace in `src/i18n/i18next.d.ts`.
- Every backend error code gets a key in `src/i18n/locales/{en,es}/errors.json`; `useErrorText()` falls back to the
  backend's English message for codes without one.
- Zod messages are translation keys (`features/example/schemas.ts`), translated when shown.
- `pnpm i18n:check` (part of `pnpm check`) fails when a key exists in one language and not the other.

### Dependencies (supply chain)

Settings live in `pnpm-workspace.yaml`:

- `minimumReleaseAge: 10080`: only versions published at least 7 days ago install.
- `trustPolicy: no-downgrade`: fails when a package loses the publishing trust it had (possible takeover).
  Reviewed exceptions are listed, pinned to exact versions, in `trustPolicyExclude`.
- `strictDepBuilds` and `allowBuilds`: dependency install scripts never run unless reviewed and listed.
- `blockExoticSubdeps`: transitive dependencies come only from the registry.
- `savePrefix: ''` and exact versions in `package.json`; CI installs with the frozen lockfile.
- Renovate (`renovate.json`) proposes updates after the same 7 days; majors need approval.

TypeScript stays on 5.9 for now: typescript-eslint supports versions below 6.1 and openapi-typescript expects 5.x.
