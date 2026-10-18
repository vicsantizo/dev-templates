#!/usr/bin/env bash
# Creates a new project from the team templates: a backend repo, a frontend repo, or both.
#
#   init-project.sh --name <name> --parts <parts> [options]
#
#   --name <name>            project name, lowercase with dashes (e.g. orders)
#   --parts <list>           comma-separated: frontend, backend, database ("database" needs "backend")
#   --group <group-id>       Java group id for the backend (e.g. com.acme); required with "backend"
#   --package <package>      Java base package (default: <group>.<name without dashes>)
#   --dest <dir>             where the repos are created (default: current directory)
#   --templates <dir>        folder holding backend-template/ and frontend-template/
#                            (default: $INIT_PROJECT_TEMPLATES or ~/Documents/projects)
#   --backend-name <name>    backend repo name (default: <name>-api)
#   --frontend-name <name>   frontend repo name (default: <name>-web)
#   --no-git                 don't run git init and the first commit
#
# Example: init-project.sh --name orders --parts frontend,backend,database --group com.acme --dest ~/code
set -euo pipefail

usage() { sed -n '2,19p' "$0" | sed 's/^# \{0,1\}//'; exit "${1:-1}"; }

NAME="" PARTS="" GROUP="" PACKAGE="" DEST="$PWD" BACKEND_NAME="" FRONTEND_NAME="" GIT=true
TEMPLATES="${INIT_PROJECT_TEMPLATES:-$HOME/Documents/projects}"
while [[ $# -gt 0 ]]; do
    case "$1" in
        --name) NAME="$2"; shift 2 ;;
        --parts) PARTS="$2"; shift 2 ;;
        --group) GROUP="$2"; shift 2 ;;
        --package) PACKAGE="$2"; shift 2 ;;
        --dest) DEST="$2"; shift 2 ;;
        --templates) TEMPLATES="$2"; shift 2 ;;
        --backend-name) BACKEND_NAME="$2"; shift 2 ;;
        --frontend-name) FRONTEND_NAME="$2"; shift 2 ;;
        --no-git) GIT=false; shift ;;
        -h | --help) usage 0 ;;
        *) echo "Unknown argument: $1" >&2; usage ;;
    esac
done

fail() { echo "error: $*" >&2; exit 1; }

[[ -n "$NAME" ]] || fail "--name is required"
[[ "$NAME" =~ ^[a-z][a-z0-9-]*$ ]] || fail "--name must be lowercase letters, digits and dashes: $NAME"
[[ -n "$PARTS" ]] || fail "--parts is required (frontend, backend, database)"

FRONTEND=false BACKEND=false DATABASE=false
IFS=',' read -r -a part_list <<< "$PARTS"
for part in "${part_list[@]}"; do
    case "$(echo "$part" | tr -d ' ')" in
        frontend) FRONTEND=true ;;
        backend) BACKEND=true ;;
        database) DATABASE=true ;;
        *) fail "unknown part: $part (use frontend, backend, database)" ;;
    esac
done
[[ "$DATABASE" == true && "$BACKEND" == false ]] && fail "\"database\" needs \"backend\": the frontend never talks to MongoDB directly"
[[ "$FRONTEND" == true || "$BACKEND" == true ]] || fail "choose at least frontend or backend"

BACKEND_NAME="${BACKEND_NAME:-$NAME-api}"
FRONTEND_NAME="${FRONTEND_NAME:-$NAME-web}"
if [[ "$BACKEND" == true ]]; then
    [[ -n "$GROUP" ]] || fail "--group is required with \"backend\" (e.g. com.acme)"
    [[ -f "$TEMPLATES/backend-template/init.sh" ]] || fail "backend template not found: $TEMPLATES/backend-template"
    [[ -e "$DEST/$BACKEND_NAME" ]] && fail "$DEST/$BACKEND_NAME already exists"
fi
if [[ "$FRONTEND" == true ]]; then
    [[ -f "$TEMPLATES/frontend-template/init.sh" ]] || fail "frontend template not found: $TEMPLATES/frontend-template"
    [[ -e "$DEST/$FRONTEND_NAME" ]] && fail "$DEST/$FRONTEND_NAME already exists"
fi
mkdir -p "$DEST"

# Build output, dependencies and local secrets never travel with a template.
copy_template() {
    rsync -a --exclude .git --exclude target --exclude node_modules --exclude dist --exclude data \
        --exclude .tanstack --exclude .env --exclude .DS_Store "$1/" "$2/"
}

first_commit() {
    [[ "$GIT" == true ]] || return 0
    (cd "$1" && git init -q -b main && git add -A && git commit -q -m "Initial commit from $2" && echo "  git: initialized, first commit on main")
}

if [[ "$BACKEND" == true ]]; then
    echo "Backend  → $DEST/$BACKEND_NAME"
    copy_template "$TEMPLATES/backend-template" "$DEST/$BACKEND_NAME"
    backend_args=()
    [[ "$DATABASE" == false ]] && backend_args+=(--no-database)
    backend_args+=("$GROUP" "$BACKEND_NAME")
    [[ -n "$PACKAGE" ]] && backend_args+=("$PACKAGE")
    (cd "$DEST/$BACKEND_NAME" && ./init.sh "${backend_args[@]}" | sed 's/^/  /' | head -5)
    first_commit "$DEST/$BACKEND_NAME" backend-template
fi

if [[ "$FRONTEND" == true ]]; then
    echo "Frontend → $DEST/$FRONTEND_NAME"
    copy_template "$TEMPLATES/frontend-template" "$DEST/$FRONTEND_NAME"
    # The example page calls the backend template's MongoDB example API; keep it only when that API exists.
    frontend_args=()
    [[ "$DATABASE" == false ]] && frontend_args+=(--no-example)
    frontend_args+=("$FRONTEND_NAME")
    (cd "$DEST/$FRONTEND_NAME" && ./init.sh "${frontend_args[@]}" | sed 's/^/  /' | head -1)
    first_commit "$DEST/$FRONTEND_NAME" frontend-template
fi

echo
echo "Created: $([[ "$BACKEND" == true ]] && echo -n "$BACKEND_NAME ($([[ "$DATABASE" == true ]] && echo "with MongoDB" || echo "no database")) ")$([[ "$FRONTEND" == true ]] && echo -n "$FRONTEND_NAME")"
echo
echo "Next:"
if [[ "$BACKEND" == true ]]; then
    echo "  cd $DEST/$BACKEND_NAME && cp .env.example .env && ./mvnw spring-boot:run     # API on :8080 (needs Java 25 and Docker)"
fi
if [[ "$FRONTEND" == true ]]; then
    echo "  cd $DEST/$FRONTEND_NAME && cp .env.example .env && docker compose up          # app on :5173"
    if [[ "$BACKEND" == true ]]; then
        echo "  then, with the backend running: pnpm api:pull && pnpm api:generate        # types from YOUR backend's spec"
    else
        echo "  set VITE_API_URL in .env to your API, then pnpm api:pull && pnpm api:generate with OPENAPI_URL=<its spec>"
    fi
fi
