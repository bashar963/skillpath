#!/usr/bin/env bash
# Starts two copies of skillpath side by side for the demo, each with its own empty in-memory
# database and the same sample profiles:
#
#   http://localhost:8080  Claude on: it reads the goals and coaches the paths
#   http://localhost:8081  Claude failing: every call times out, so the rules answer and say why
#
# Claude's answers for the sample profiles are fetched before the script reports ready, so no
# spinner shows up in the recording. Ctrl+C stops both.
#
# Usage: demo/start.sh   (from any folder; on Windows, run it in Git Bash)
# Claude needs credentials: run `ant auth login` once, or set ANTHROPIC_API_KEY. Never put a key
# in this file.
set -euo pipefail

cd "$(dirname "$0")/.."
java="${JAVA_HOME:+$JAVA_HOME/bin/}java"
jar=build/libs/skillpath-0.0.1-SNAPSHOT.jar
logs=build/demo
mkdir -p "$logs"

if [[ -z "${ANTHROPIC_API_KEY:-}" ]] && ! command -v ant > /dev/null; then
	echo "Warning: no ANTHROPIC_API_KEY and no 'ant' sign-in found. Port 8080 will fall back to the rules too." >&2
fi

for port in 8080 8081; do
	if curl -s -o /dev/null "localhost:$port"; then
		echo "Port $port is already in use, maybe by ./gradlew bootRun. Stop it, then run this again." >&2
		exit 1
	fi
done

echo "Building the jar..."
./gradlew -q bootJar

pids=()
stop() {
	echo
	echo "Stopping..."
	kill "${pids[@]}" 2> /dev/null || true
}
trap stop EXIT

start() { # port, log name, extra environment as NAME=value
	local port=$1 name=$2
	shift 2
	env "$@" "$java" -jar "$jar" --server.port="$port" \
		--spring.datasource.url="jdbc:h2:mem:demo-$port;DB_CLOSE_DELAY=-1" > "$logs/$name.log" 2>&1 &
	pids+=($!)
}

start 8080 claude
start 8081 fallback SKILLPATH_AGENT_TIMEOUT=1ms

for port in 8080 8081; do
	printf "Waiting for port %s" "$port"
	for _ in $(seq 1 60); do
		curl -sf "localhost:$port/actuator/health" > /dev/null && break
		printf "."
		sleep 1
	done
	curl -sf "localhost:$port/actuator/health" > /dev/null || { echo " did not start, see $logs/"; exit 1; }
	echo " up"
done

demo/seed.sh http://localhost:8080
demo/seed.sh http://localhost:8081

cat << EOF

Ready.
  Claude on:      http://localhost:8080
  Claude failing: http://localhost:8081
  Logs:           $logs/
Press Ctrl+C to stop both.
EOF
wait
