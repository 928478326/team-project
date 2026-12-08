#!/bin/sh
set -eu

demo_dir=$(CDPATH= cd "$(dirname "$0")" && pwd)
repo_dir=$(CDPATH= cd "$demo_dir/../.." && pwd)
session_dir=$(mktemp -d "${TMPDIR:-/tmp}/campusbuddy-XXXXXX")

# Match with Gemini needs a key: take it from the environment, else from the git-ignored .env at the repository root.
if [ -z "${CAMPUSBUDDY_LLM_API_KEY:-}" ] && [ -f "$repo_dir/.env" ]; then
    CAMPUSBUDDY_LLM_API_KEY=$(sed -n 's/^CAMPUSBUDDY_LLM_API_KEY=//p' "$repo_dir/.env" | head -n 1)
    export CAMPUSBUDDY_LLM_API_KEY
fi
if [ -z "${CAMPUSBUDDY_LLM_API_KEY:-}" ]; then
    echo "CAMPUSBUDDY_LLM_API_KEY is not set. Match with Gemini will keep the local ranking." >&2
fi

mvn -q -f "$repo_dir/pom.xml" compile \
    org.apache.maven.plugins:maven-dependency-plugin:3.7.0:build-classpath \
    -DincludeScope=runtime "-Dmdep.outputFile=$session_dir/classpath"

mkdir "$session_dir/data"
cp "$demo_dir/starting-campus.db" "$session_dir/data/campusbuddy.db"
TZ=America/Toronto sqlite3 "$session_dir/data/campusbuddy.db" < "$demo_dir/refresh.sql"

cd "$session_dir"
echo "Rehearsal database: $session_dir/data/campusbuddy.db"
exec java -cp "$repo_dir/target/classes:$(cat classpath)" "$demo_dir/Rehearsal.java"
