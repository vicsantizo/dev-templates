#!/usr/bin/env bash
# Turns this template into a new project, then deletes itself.
#
#   ./init.sh [--no-database] <group-id> <artifact-id> [base-package]
#   ./init.sh com.acme orders                 -> package com.acme.orders, with MongoDB
#   ./init.sh com.acme order-api com.acme.order
#   ./init.sh --no-database com.acme gateway  -> no MongoDB: drops it and the example feature
set -euo pipefail

OLD_GROUP="com.example"
OLD_ARTIFACT="backend-template"
OLD_PACKAGE="com.example.template"

usage() {
    sed -n '2,8p' "$0" | sed 's/^# \{0,1\}//'
    exit 1
}

DATABASE=true
args=()
for arg in "$@"; do
    case "$arg" in
        --no-database) DATABASE=false ;;
        -h | --help) usage ;;
        -*) echo "Unknown option: $arg"; usage ;;
        *) args+=("$arg") ;;
    esac
done
[[ ${#args[@]} -lt 2 || ${#args[@]} -gt 3 ]] && usage

NEW_GROUP="${args[0]}"
NEW_ARTIFACT="${args[1]}"
NEW_PACKAGE="${args[2]:-$NEW_GROUP.${NEW_ARTIFACT//-/}}"

java_name='^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)*$'
[[ "$NEW_GROUP" =~ $java_name ]] || { echo "Invalid group id: $NEW_GROUP (lowercase, dot-separated)"; exit 1; }
[[ "$NEW_PACKAGE" =~ $java_name ]] || { echo "Invalid package: $NEW_PACKAGE (lowercase, dot-separated)"; exit 1; }
[[ "$NEW_ARTIFACT" =~ ^[a-z][a-z0-9-]*$ ]] || { echo "Invalid artifact id: $NEW_ARTIFACT (lowercase letters, digits, dashes)"; exit 1; }

cd "$(dirname "$0")"
[[ -d "src/main/java/${OLD_PACKAGE//.//}" ]] || { echo "Already initialized: ${OLD_PACKAGE} not found."; exit 1; }

echo "group:    $NEW_GROUP"
echo "artifact: $NEW_ARTIFACT"
echo "package:  $NEW_PACKAGE"
echo "database: $DATABASE"

# 1. Optional parts. Files mark them with `init:<part>:begin` / `init:<part>:end` lines (in any comment syntax).
#    remove_region <part> deletes the marked lines and everything between; keep_region <part> deletes only the markers.
marked_files() { grep -rl --exclude=init.sh --exclude-dir=target --exclude-dir=.git 'init:[a-z-]*:begin' . || true; }
remove_region() {
    for f in $(marked_files); do
        PART="$1" perl -0pi -e 's/^[^\n]*init:\Q$ENV{PART}\E:begin[^\n]*\n.*?^[^\n]*init:\Q$ENV{PART}\E:end[^\n]*\n//gms' "$f"
    done
}
keep_region() {
    for f in $(marked_files); do
        PART="$1" perl -pi -e '$_ = "" if /init:\Q$ENV{PART}\E:(?:begin|end)/' "$f"
    done
}

old_main="src/main/java/${OLD_PACKAGE//.//}"
old_test="src/test/java/${OLD_PACKAGE//.//}"
if [[ "$DATABASE" == true ]]; then
    keep_region database
    remove_region no-database
else
    remove_region database
    keep_region no-database
    # The example feature is a MongoDB CRUD sample; without a database it goes too.
    rm -rf "$old_main/features/example" "$old_test/features/example" "$old_test/TestcontainersConfiguration.java"
    mkdir -p "$old_main/features"
    cat > "$old_main/features/package-info.java" <<EOF
/** One package per feature: controller/, service/, dto/, error/ (see README.md). */
package ${OLD_PACKAGE}.features;
EOF
    perl -pi -e 's/ · MongoDB 9\.0//; s/MongoDB, MinIO and/MinIO and/g; s/MongoDB and MinIO/MinIO/g; s/real MongoDB and MinIO/real MinIO/g;
                 s/Dev-only defaults for MongoDB, MinIO and CORS/Dev-only defaults for MinIO and CORS/; s/A missing MongoDB URI or storage setting/A missing storage setting/;
                 s/ in the owning\n?\s*MongoDB document/ in the owning record/; s/`SPRING_MONGODB_URI`, //' README.md
fi

# 2. Move the Java sources to the new package folders.
for root in src/main/java src/test/java; do
    old_dir="$root/${OLD_PACKAGE//.//}"
    new_dir="$root/${NEW_PACKAGE//.//}"
    [[ -d "$old_dir" ]] || continue
    tmp="$(mktemp -d)"
    mv "$old_dir"/* "$tmp"/
    find "$root" -type d -empty -delete
    mkdir -p "$new_dir"
    mv "$tmp"/* "$new_dir"/
    rmdir "$tmp"
done

# 3. Rewrite names in text files (package first: it contains the old group id).
files=$(find . -type f \( -name '*.java' -o -name '*.xml' -o -name '*.yml' -o -name '*.yaml' \
            -o -name '*.md' -o -name '*.properties' -o -name 'Dockerfile' \) \
            -not -path './target/*' -not -path './.git/*')
export OLD_PACKAGE NEW_PACKAGE OLD_ARTIFACT NEW_ARTIFACT OLD_GROUP NEW_GROUP
for f in $files; do
    perl -pi -e 's/\Q$ENV{OLD_PACKAGE}\E/$ENV{NEW_PACKAGE}/g; s/\Q$ENV{OLD_ARTIFACT}\E/$ENV{NEW_ARTIFACT}/g' "$f"
done
perl -pi -e 's{<groupId>\Q$ENV{OLD_GROUP}\E</groupId>}{<groupId>$ENV{NEW_GROUP}</groupId>}' pom.xml

# 4. Drop the template-only parts.
perl -0pi -e 's/<!-- template:start -->.*?<!-- template:end -->\n*//s' README.md
rm -- "$0"

echo
echo "Done. Next:"
echo "  cp .env.example .env"
if [[ "$DATABASE" == true ]]; then
    echo "  ./mvnw spring-boot:run      # starts MongoDB and MinIO through docker compose"
else
    echo "  ./mvnw spring-boot:run      # starts MinIO through docker compose"
fi
echo "  open http://localhost:8080/swagger-ui.html"
