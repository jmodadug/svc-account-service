# CLAUDE.md

Guidance for Claude Code (and new developers) working in this repo.

## What this is
`svc-account-service`: accounts for the ride-hailing platform (riders, drivers, admins, driver onboarding).
Phone OTP login. REST under `/v1`.

**Auth is switched off for now.** Login returns the user; profile endpoints take the user id from the `X-User-Id` header. No JWTs, no Spring Security. It comes back later via the shared library lib-auth (repo jmodadug/lib-auth).

Java 21 · Spring Boot 4.1 · Gradle (wrapper) · PostgreSQL 17 · Liquibase · Lombok · springdoc (Swagger)

## Modules
| Module | What goes in it |
|---|---|
| `account-service-contract` | Request/response records (`com.rideapp.account.model`) and enums. No Spring, no entities. Other services may depend on it. |
| `account-service-db-scripts` | Liquibase changelogs in `src/main/resources/db/changelog` (master XML + formatted-SQL files in `changes/`). |
| `account-service` | The Spring Boot app: config, constants, controller, service, repository, entity, mapper, exception, integration, util. |

## Commands
```bash
# needs PostgreSQL: database rideapp on localhost:5432, user/password accounts (application.yml)
./gradlew bootRun --args='--spring.profiles.active=local'   # API on :8081, Swagger at /swagger-ui.html
cicd/scripts/run-unit-tests.sh                              # all tests (needs the Postgres above)
./gradlew build                                             # compile + test + jars
```

## Rules
- Work on branch `feature-intial-code-setup` unless told otherwise; open a PR to `main` (CI runs on PRs).
- Controllers are thin: validate, call a service, return a model. They never touch repositories or entities.
- Services hold the logic and transactions (`@Transactional`, `readOnly = true` for reads) and never return entities; map with `ResponseMapper`.
- Request/response classes are Java records in `model`; entities are classes with Lombok `@Getter`, `@NoArgsConstructor(access = PROTECTED)`, and `@Setter` only on fields that may change.
- Paths live in `constants/ApiPaths`; business limits in `constants/AppConstants`; settings in `application.yml` as plain local values (other environments override them with env vars like `SPRING_DATASOURCE_PASSWORD`). Never put a real password in it: the repo is public.
- Schema changes: add `changes/NNN-description.sql` (formatted SQL, `--changeset rideapp:NNN-...` with `--rollback`) and include it in `db.changelog-master.xml`. Never edit a changeset that has already run.
- Errors: throw `ApiException`; `GlobalExceptionHandler` turns it into problem JSON.
- Every endpoint gets `@Operation(summary = ...)`. Until auth is back, take the user id with `@RequestHeader(ApiPaths.USER_ID_HEADER) UUID userId`.
- After adding or changing a dependency, run `./gradlew resolveAndLockAll --write-locks` and commit the changed `gradle.lockfile`s.
- Driver document files go through `integration/storage/DocumentStorage` (local folder now, S3 later); never store files in the database.
- Admin endpoints call `AdminService.requireAdmin` first.
- Never commit secrets (`.env*` is ignored).
- Add or update tests in `AccountFlowTest` (MockMvc against real Postgres) for every endpoint change.
