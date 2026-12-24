# CLAUDE.md

Guidance for Claude Code (and new developers) working in this repo.

## What this is
`svc-account-service`: accounts for the ride-hailing platform (riders, drivers, admins, driver onboarding).
Phone OTP login, JWT access tokens + rotating refresh tokens. REST under `/v1`.

Security comes from the shared library **lib-auth** (`com.rideapp:lib-auth`, repo jmodadug/lib-auth): `@EnableRideAppSecurity`, `@CurrentUserId`, `Roles`.

Java 21 · Spring Boot 4.1 · Gradle (wrapper) · PostgreSQL 17 · Flyway · Lombok · springdoc (Swagger)

## Modules
| Module | What goes in it |
|---|---|
| `account-service-contract` | Request/response records (`com.rideapp.account.model`) and enums. No Spring, no entities. Other services may depend on it. |
| `account-service-db-scripts` | Flyway migrations in `src/main/resources/db/migration`. |
| `account-service` | The Spring Boot app: config, constants, controller, service, repository, entity, mapper, exception, integration, util. |

## Commands
Downloading lib-auth needs `gpr.user` / `gpr.key` (token with read:packages) in `~/.gradle/gradle.properties`.

```bash
# needs PostgreSQL running (default localhost:5432/accounts; override with DB_URL, DB_USER, DB_PASSWORD)
./gradlew bootRun --args='--spring.profiles.active=local'   # API on :8081, Swagger at /swagger-ui.html
cicd/scripts/run-unit-tests.sh                              # all tests (needs the Postgres above)
./gradlew build                                             # compile + test + jars
```

## Rules
- Work on branch `feature-intial-code-setup` unless told otherwise; open a PR to `main` (CI runs on PRs).
- Controllers are thin: validate, call a service, return a model. They never touch repositories or entities.
- Services hold the logic and transactions (`@Transactional`, `readOnly = true` for reads) and never return entities; map with `ResponseMapper`.
- Request/response classes are Java records in `model`; entities are classes with Lombok `@Getter`, `@NoArgsConstructor(access = PROTECTED)`, and `@Setter` only on fields that may change.
- Paths live in `constants/ApiPaths`; business limits in `constants/AppConstants`; durations and secrets in `application.yml` (env vars).
- Schema changes: add a new `V<n>__description.sql`. Never edit a migration that has already run.
- Errors: throw `ApiException`; `GlobalExceptionHandler` turns it into problem JSON.
- Every endpoint gets `@Operation(summary = ...)` and `@PreAuthorize(Roles....)`; take the user id with `@CurrentUserId UUID userId`, never from the request.
- New open paths go in `rideapp.auth.public-paths` in application.yml.
- After adding or changing a dependency, run `./gradlew resolveAndLockAll --write-locks` and commit the changed `gradle.lockfile`s.
- Never commit secrets (`.env*` is ignored). `JWT_SECRET` must be set outside local dev.
- Add or update tests in `AccountFlowTest` (MockMvc against real Postgres) for every endpoint change.
