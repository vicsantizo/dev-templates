# dev-templates

The starting point for every new project: the backend and frontend templates, the tech-stack notes they follow, and the Claude Code skill that creates projects from them.

| Folder | What it is |
| --- | --- |
| `backend-template/` | Spring Boot 4.1, Java 25, MongoDB, MinIO or filesystem storage, Testcontainers, Docker, CI. See its README. |
| `frontend-template/` | React 19, TanStack Router/Query/Form, Tailwind, shadcn/ui, i18n (en, es), generated API types, Docker, CI. See its README. |
| `tech-stack/` | Why the stack is what it is: overview, backend and frontend notes. |
| `skills/init-project/` | Claude Code skill: `/init-project` creates a new backend and/or frontend from these templates and wires them together. |

## Start a project

With Claude Code, install the skill once, then run `/init-project`:

```bash
cp -R skills/init-project ~/.claude/skills/
export INIT_PROJECT_TEMPLATES="$PWD"
```

`INIT_PROJECT_TEMPLATES` tells the skill where the templates are (it defaults to `~/Documents/projects`).

By hand: copy a template folder, then run its `init.sh` (each README explains the arguments).

## Changing the templates

Commits follow the team's git standard: Conventional Commits with a scope (`feat(backend): …`, `fix(frontend): …`, `docs(stack): …`), on a feature branch, merged through a pull request.

Each template keeps its own CI in `.github/workflows/`. GitHub doesn't run those from subfolders: they become active in the projects created from the templates.
