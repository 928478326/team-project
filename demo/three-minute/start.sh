#!/bin/sh
set -eu

demo_dir=$(CDPATH= cd "$(dirname "$0")" && pwd)
repo_dir=$(CDPATH= cd "$demo_dir/../.." && pwd)
session_dir=$(mktemp -d "${TMPDIR:-/tmp}/campusbuddy-XXXXXX")

mvn -q -f "$repo_dir/pom.xml" compile \
    org.apache.maven.plugins:maven-dependency-plugin:3.7.0:build-classpath \
    -DincludeScope=runtime "-Dmdep.outputFile=$session_dir/classpath"

mkdir "$session_dir/data"
cp "$demo_dir/starting-campus.db" "$session_dir/data/campusbuddy.db"
TZ=America/Toronto sqlite3 "$session_dir/data/campusbuddy.db" < "$demo_dir/refresh.sql"

cd "$session_dir"
echo "Rehearsal database: $session_dir/data/campusbuddy.db"
exec java -cp "$repo_dir/target/classes:$(cat classpath)" "$demo_dir/Rehearsal.java"
