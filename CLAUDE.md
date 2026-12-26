# CLAUDE.md

Guidance for Claude Code (and new developers) working in this repo.

## What this is
`account-service`: accounts for the ride-hailing platform (riders, drivers, admins, driver onboarding).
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
- Services hold the logic and never return entities; map with `ResponseMapper`.
- Request/response classes are Java records in `model` (records already have `toString`; override it to mask secrets such as login codes). Null fields are left out of JSON (`spring.jackson.default-property-inclusion: non_null`).
- Entities are classes with Lombok `@Getter`, `@Builder` (+ `@Builder.Default` for fields with a default), `@NoArgsConstructor(access = PROTECTED)`, `@AllArgsConstructor(access = PRIVATE)`, and `@Setter` only on fields that may change. Create them with `X.builder()...build()`. No `@Data`/`@ToString` on entities.
- `@Transactional` only where one method writes to more than one table (or must keep a write when it throws). Single-table methods call `repository.save(...)` explicitly instead.
- Logging: `@Slf4j`, never `LoggerFactory`. Log business events at INFO with **ids only** (user, document, vehicle, otp ids). Never log phone numbers, names, emails, login codes, file names, addresses, request bodies or query strings. Every line carries the request id (`X-Request-Id`, set by `RequestLoggingFilter`).
- Paths live in `constants/ApiPaths`. Every business setting or limit lives in `application.yml` under `app.*`, read through a `@ConfigurationProperties` record in `config/` (`OtpProperties`, `ProfileProperties`, `DocumentProperties`). No hard-coded limits in code; the only exception is `@Size` limits that mirror database column sizes (annotations need constants). Other environments override values with env vars like `SPRING_DATASOURCE_PASSWORD`. Never put a real password in `application.yml`: the repo is public.
- Lombok everywhere: `@RequiredArgsConstructor` for Spring beans (final fields, no hand-written constructors), `@NoArgsConstructor(access = PRIVATE)` for static helper classes.
- Controllers return JSON by default; don't add `produces` unless an endpoint returns something else. Add `consumes` only for non-JSON bodies (multipart uploads).
- **One schema per service** in the shared `rideapp` database (this one: `accounts`, `app.database.schema`). Connections, Hibernate and Liquibase (including its history tables) all use it; `DatabaseSchemaInitializer` creates it on startup. Never read or write another service's schema: call that service instead.
- Every entity that can change has `@Version private Long version;` (optimistic locking). A stale save fails with 409 "changed by someone else".
- Lists that can grow take `?page=0&size=20` and return `PageResponse` (size defaults to `app.paging.default-size`, capped at `app.paging.max-size`). Small, bounded lists (a user's saved places, vehicles, documents) stay plain lists.
- Calls to other services go through `integration/http/ServiceClientFactory` only (timeouts, X-Request-Id passed on, one log line per call, retries for GET only). One small client class per service in `integration/<service>/`. Never retry POST/PUT/PATCH/DELETE.
- Schema changes: add `changes/NNN-description.sql` (formatted SQL, `--changeset rideapp:NNN-...` with `--rollback`) and include it in `db.changelog-master.xml`. Never edit a changeset that has already run.
- Browsers may call the API only from the websites in `app.cors.allowed-origins` (`CorsConfig`, `CorsProperties`). Add a web app's address there; never allow `*`.
- Errors: throw `ApiException`; `GlobalExceptionHandler` turns it into problem JSON.
- Every endpoint gets `@Operation(summary = ...)`. Until auth is back, take the user id with `@RequestHeader(ApiPaths.USER_ID_HEADER) UUID userId`.
- After adding or changing a dependency, run `./gradlew resolveAndLockAll --write-locks` and commit the changed `gradle.lockfile`s.
- Driver document files go through `integration/storage/DocumentStorage` (local folder now, S3 later); never store files in the database.
- Admin endpoints call `AdminService.requireAdmin` first.
- Never commit secrets (`.env*` is ignored).
- Add or update tests in `AccountFlowTest` (MockMvc against real Postgres) for every endpoint change.
