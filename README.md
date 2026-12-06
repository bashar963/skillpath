# skillpath

A service that builds a learning path from the skills you have to the skills a goal needs: a role,
a project, or a new stack.

**Stack:** Java 25, Spring Boot 4.2, Gradle (Kotlin DSL), H2 (file mode), Flyway.

> Work in progress. This README grows as the capabilities land.

## Capabilities

| Capability | Status |
|---|---|
| Skill graph: catalog from `skills.json`, prerequisites, custom skills | done |
| Skill profile: skills, levels, experience, goal | planned |
| Gap analysis from the skill graph (`skills.json`), with skills added or removed | planned |
| Learning path to the missing skills | planned |
| Progress check: done, next, and what changes when the path changes | planned |
| Agent feature with a deterministic fallback when the LLM call fails | planned |

## Run it locally

Requirements: JDK 25. Gradle is not needed; the wrapper downloads it.

```bash
./gradlew bootRun        # starts on http://localhost:8080
./gradlew build          # compiles and runs the tests
```

Health check: `curl http://localhost:8080/actuator/health`

## API

| Method and path | What it does |
|---|---|
| `GET /api/skills?q=react` | Skills sorted by name, optionally filtered by part of the name |
| `GET /api/skills/{id}` | One skill with its prerequisites (root first) and children |
| `POST /api/skills` `{"name": "PL/pgSQL", "parentId": 14}` | Adds a custom skill (`parentId` optional) |

Errors are RFC 9457 problem details (`application/problem+json`).

Data is stored in `./data/` (H2 file database, git-ignored). Delete that folder to start fresh.

## Repository layout

- `src/main/resources/skills.json`: the skill graph given by the challenge.
- `.worklog/README.md`: decision log (D1, D2, …), linked to commits with `Decision: Dn` trailers.
- `CLAUDE.md`: instructions for the coding agent.
- `docs/`: the challenge brief and the stack tiers table.
