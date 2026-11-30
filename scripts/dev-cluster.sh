#!/usr/bin/env bash
set -euo pipefail
set -m

cd "$(dirname "${BASH_SOURCE[0]}")/.."

if [[ -z "${JAVA_HOME:-}" ]]; then
    JAVA_HOME="$(/usr/libexec/java_home -v 21 2>/dev/null || /usr/libexec/java_home)"
fi
export JAVA_HOME
JAVA="$JAVA_HOME/bin/java"

export PORT="${PORT:-8080}"
export API_URL="${API_URL:-ws://localhost:$PORT/api}"
CLIENT_STORAGES="${CLIENT_STORAGES:-first second}"

./gradlew --quiet --console=plain :server:installDist :composeApp:exportDesktopRuntimeClasspath

groups=()

stop() {
    for group in "${groups[@]}"; do
        kill -TERM "-$group" 2>/dev/null || true
    done
}
trap stop EXIT INT TERM

launch() {
    local label="$1"
    shift
    ("$@" 2>&1 | while IFS= read -r line; do printf '[%s] %s\n' "$label" "$line"; done) &
    groups+=("$!")
}

launch server server/build/install/server/bin/server

classpath="$(cat composeApp/build/desktop-runtime-classpath.txt)"
for storage in $CLIENT_STORAGES; do
    launch "$storage" env storage="$storage" API_URL="$API_URL" "$JAVA" -cp "$classpath" MainKt
done

wait
