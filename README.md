# svc-account-service

Accounts: riders, drivers, admins and driver onboarding.

Java 21 · Spring Boot 4 · Gradle · PostgreSQL · Liquibase

## What it does today

> **Auth is switched off for now.** After login, the app sends the user's id in the `X-User-Id` header. Tokens (JWT via lib-auth) come back later.

| Endpoint | Needs | What it does |
|---|---|---|
| `POST /v1/auth/otp/send` | open | Text a 6-digit login code to a US phone number |
| `POST /v1/auth/otp/verify` | open | Check the code → the user. Creates the account on first login (`newUser: true`) |
| `GET /v1/profile` | `X-User-Id` | The signed-in user, with driver info if they drive |
| `PATCH /v1/profile` | `X-User-Id` | Set name (finishes sign-up) and/or email |
| `GET/POST /v1/saved-places`, `DELETE …/{id}` | `X-User-Id` | Home, Work and other shortcuts (max 10) |
| `POST /v1/driver` | `X-User-Id` | Apply to drive (`{"plan":"PRO"}` or COMMISSION) |
| `PUT /v1/driver/plan` | `X-User-Id` | Switch plan |
| `GET/POST /v1/vehicles` | `X-User-Id` | A driver's cars |
| `GET /actuator/health` | open | Health check |

Errors are problem JSON: `{"status":400,"detail":"That code isn't right. 4 tries left."}`

### Login rules

- Codes: 6 digits, valid 5 minutes, 5 wrong tries, one new code per 30 seconds, max 5 per hour per phone. Only a hash is stored.
- **No SMS is sent yet** (`LoggingSmsSender`). With the `local` profile the code is returned as `devCode` in the response.

## Run it locally

You need JDK 21 and a running PostgreSQL with a `rideapp` database. Gradle comes with the project (`./gradlew`).
The app connects to database `rideapp` on `localhost:5432` as user `accounts` / password `accounts` (set in `application.yml`). Create that user once:

```sql
CREATE ROLE accounts WITH LOGIN PASSWORD 'accounts';
ALTER DATABASE rideapp OWNER TO accounts;
```

```bash
./gradlew bootRun --args='--spring.profiles.active=local'   # API on http://localhost:8081
```

Try it:

```bash
curl -s -X POST localhost:8081/v1/auth/otp/send -H 'Content-Type: application/json' \
  -d '{"phone":"479-555-0100"}'
# → {"phone":"+14795550100","expiresInSeconds":300,"resendInSeconds":30,"devCode":"123456"}

curl -s -X POST localhost:8081/v1/auth/otp/verify -H 'Content-Type: application/json' \
  -d '{"phone":"479-555-0100","code":"123456"}'
```

Tests run against that same database: `cicd/scripts/run-unit-tests.sh`. CI does the same with a Postgres service container.

## Modules

| Module | Contents |
|---|---|
| `account-service-contract` | Request/response records (`model`) and enums, shared with other services |
| `account-service-db-scripts` | Liquibase changelogs (`db/changelog`) |
| `account-service` | The Spring Boot app |

## Code layout (account-service)

```
com.rideapp.account
├── config        Spring config: OTP settings, Clock
├── constants     API paths and business limits
├── controller    REST endpoints (thin: validate, call a service, return a response)
├── service       Business logic and transactions
├── repository    Spring Data JPA repositories (the data access layer)
├── entity        JPA entities, one per table
├── mapper        Entity → response conversion
├── exception     ApiException + global error handler (problem JSON)
├── integration   Outside providers (sms: SmsSender, Twilio later)
└── util          Small helpers: phone numbers, hashing
```

`model` (requests and responses) and `enums` live in `account-service-contract`.

Rule of thumb: controllers never touch repositories or entities directly; services never return entities.

## CI/CD

GitHub Actions (`.github/workflows/ci.yml`) calls the scripts in `cicd/scripts`, so you can run the same steps locally:

| Script | What it does |
|---|---|
| `artifact-set-version.sh` | Sets the build version: `0.1.<run number>` on main, `0.1.0-<sha>-SNAPSHOT` elsewhere |
| `run-unit-tests.sh` | Runs all tests against Postgres |
| `artifact-build.sh` | `./gradlew assemble` + `docker build` → `ghcr.io/jmodadug/svc-account-service:<version>` |
| `artifact-push.sh` | Pushes the image (and `:latest` on main) to GitHub Container Registry |

After changing dependencies, refresh the per-module `gradle.lockfile`s with `./gradlew resolveAndLockAll --write-locks` and commit them.

Pull requests run version → tests → build. Pushes to `main` also push the image.

## Configuration

Values live in `application.yml` (local development values). In other environments, an environment variable with the
property's name in capitals replaces it:

| Property | Local value | Environment variable |
|---|---|---|
| `spring.datasource.url` / `username` / `password` | `localhost:5432/rideapp`, `accounts` / `accounts` | `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` |
| `app.otp.pepper` | dev-only value | `APP_OTP_PEPPER` (**set a real secret outside local dev**) |
| `app.otp.expose-code` | false (true with the `local` profile) | `APP_OTP_EXPOSE_CODE` |
| `server.port` | 8081 | `SERVER_PORT` |

## Database

Liquibase runs on startup. Changes live in `account-service-db-scripts/src/main/resources/db/changelog`:

- `db.changelog-master.yaml` lists the files in order.
- `changes/NNN-description.sql` are SQL files in Liquibase's formatted-SQL style: each table or change is a
  `--changeset rideapp:<id>` with a `--rollback` line.

Never edit a changeset that has run anywhere (Liquibase checks a checksum and stops). Add `changes/002-....sql`
and include it in the master file. Liquibase records what ran in the `databasechangelog` table.
Hibernate only validates the schema (`ddl-auto: validate`).

## Next

- Driver documents upload + admin approval (tables already exist)
- Background checks (Checkr)
- Real SMS (Twilio Verify)
- Admin endpoints (search, suspend)
