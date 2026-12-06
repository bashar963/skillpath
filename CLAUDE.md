# skillpath: agent instructions

Hackathon entry: a service that builds learning paths into an unfamiliar stack.
Built in **Java 25 + Spring Boot 4** by a developer whose home stack is Kotlin.
Judges score how *idiomatic Java* the code is, so write Java, not Kotlin-in-Java.

## Build and run

- JDK: `JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"` (JDK 25) if `java` is not on PATH.
- Build and test: `./gradlew build`
- Run: `./gradlew bootRun` (port 8080)

## Java conventions (enforced in review)

- Package by feature (`skillgraph`, `profile`, `gap`, `path`, `progress`, `agent`), not by layer.
  The only subpackage is `<feature>/dto` for API request/response records (D10); entities,
  repositories and helpers stay flat in the feature package so they can stay package-private.
- Immutable value types are `record`s. Closed sets of variants are `sealed interface`s handled with pattern-matching `switch` (no `default` branch, so the compiler checks exhaustiveness).
- `Optional` only as a return type, never as a field or parameter. Never return `null` from a public method.
- Constructor injection only; no field `@Autowired`. One public constructor, no Lombok.
- JPA entities stay inside their feature package; controllers expose records (DTOs), never entities.
- Validation with Jakarta Bean Validation on request records; errors are returned as RFC 9457 `ProblemDetail`.
- Prefer streams and `List.copyOf`/`Map.copyOf` for unmodifiable collections; `var` only where the type is obvious from the right side.
- Tests: JUnit 5 + AssertJ. Pure domain logic gets plain unit tests; web layer gets `@WebMvcTest`; one `@SpringBootTest` smoke test.

## LLM rules

- Every LLM call goes through one interface and has a deterministic fallback. A failed, slow or
  malformed LLM response must never fail a user request; the response says which source answered.
- LLM output that names skills is validated against the skill graph before use.
- No API keys in the repo, logs or database. Keys come from environment variables only.

## Hackathon rules for commits

- Decisions are logged in `.worklog/README.md` as D1, D2, … in the same commit as (or before) the first code that carries them out.
- Every commit that carries out a decision ends with a trailer line per decision: `Decision: D4`.
- Never squash, rebase, amend pushed commits, or force-push.
- No client code or client data; sample users are invented.
