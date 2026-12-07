#!/usr/bin/env bash
# Adds the three sample profiles to a running skillpath, then asks for each gap and path once so
# Claude's answers are stored before the demo. The people are invented. Profiles whose name is
# already there are left alone, so running it twice adds nothing.
#
# Usage: demo/seed.sh [base URL]   (default http://localhost:8080)
set -euo pipefail

base="${1:-http://localhost:8080}"
api="$base/api/v1/profiles"
existing=$(curl -sf "$api?size=100")

profile() { # name, JSON body
	local name=$1 body=$2 id
	if grep -q "\"name\":\"$name\"" <<< "$existing"; then
		echo "  $name is already there"
		return
	fi
	id=$(curl -sf -H 'Content-Type: application/json' -d "$body" "$api" | sed -E 's/^\{"id":([0-9]+).*/\1/')
	# One after the other: the path needs the gap, so asking for both at once would ask Claude twice.
	local gap path
	gap=$(curl -sf "$api/$id/gap" | grep -o '"source":"[A-Z_]*"' | head -1 | cut -d'"' -f4)
	path=$(curl -sf "$api/$id/path" | grep -o '"coaching":{"source":"[A-Z]*"' | grep -o '[A-Z]*"$' | tr -d '"')
	echo "  $name (profile $id): gap from $gap, path coached by $path"
}

echo "Seeding $base"

# A Kotlin and Android developer heading for Java backend work: the stack distance this
# challenge is about. Claude should tell them to skip the syntax they already know.
profile Sam '{"name": "Sam", "yearsOfExperience": 6,
	"skills": [{"skillId": 124, "level": "EXPERT", "years": 6}, {"skillId": 110, "level": "ADVANCED", "years": 5}],
	"goal": {"type": "role", "title": "Java backend developer"}}'

# A frontend developer with a project goal, which no role template covers.
profile Lea '{"name": "Lea", "yearsOfExperience": 5,
	"skills": [{"skillId": 7, "level": "ADVANCED", "years": 5}, {"skillId": 9, "level": "ADVANCED", "years": 3},
		{"skillId": 21, "level": "EXPERT", "years": 5}, {"skillId": 22, "level": "ADVANCED", "years": 5}],
	"goal": {"type": "project", "description": "A mobile app that tracks running routes and syncs them to a web dashboard"}}'

# A junior with a stack goal: the skill graph alone decides, and no LLM is needed.
profile Omar '{"name": "Omar", "yearsOfExperience": 2,
	"skills": [{"skillId": 56, "level": "INTERMEDIATE", "years": 2}, {"skillId": 92, "level": "BEGINNER", "years": 1}],
	"goal": {"type": "stack", "skillId": 80}}'
