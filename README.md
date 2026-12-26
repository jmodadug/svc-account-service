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
| `PATCH /v1/profile` | `X-User-Id` | Set first and last name (finishes sign-up), email, optional gender |
| `GET/POST /v1/saved-places`, `DELETE …/{id}` | `X-User-Id` | Home, Work and other shortcuts (max 10) |
| `POST /v1/driver` | `X-User-Id` | Apply to drive (`{"plan":"PRO"}` or COMMISSION) |
| `PUT /v1/driver/plan` | `X-User-Id` | Switch plan |
| `GET/POST /v1/vehicles` | `X-User-Id` | A driver's cars |
| `POST /v1/driver/documents` | `X-User-Id` | Upload a document (multipart: `type`, `file`, `expiresOn`) |
| `GET /v1/driver/documents`, `GET …/{id}/file` | `X-User-Id` | The driver's current documents and their review status |
| `GET /v1/admin/drivers?status=PENDING` | admin | Driver applications waiting for review |
| `GET /v1/admin/drivers/{id}` | admin | One driver: profile, vehicles, documents, what blocks approval |
| `POST /v1/admin/documents/{id}/approve` · `/reject` | admin | Review one document (reject needs `{"reason": "..."}`) |
| `GET /v1/admin/documents/{id}/file` | admin | Open a document |
| `POST /v1/admin/drivers/{id}/approve` · `/reject` | admin | Approve (only when everything is in order) or reject a driver |
| `POST /v1/admin/users/{id}/suspend` · `/reinstate` | admin | Block or unblock a user |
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
| `app.otp.*` | code-digits 6, ttl 5m, resend-wait 30s, max-attempts 5, max-codes-per-hour 5 | `APP_OTP_TTL`, ... |
| `app.profile.*` | max-saved-places 10, oldest-vehicle-age-years 15 | `APP_PROFILE_MAX_SAVED_PLACES`, ... |
| `app.documents.*` | max-size 10MB, allowed file types, local-dir `uploads` | `APP_DOCUMENTS_MAX_SIZE`, ... |

## Database

Liquibase runs on startup. Changes live in `account-service-db-scripts/src/main/resources/db/changelog`:

- `db.changelog-master.xml` lists the files in order.
- `changes/NNN-description.sql` are SQL files in Liquibase's formatted-SQL style: each table or change is a
  `--changeset rideapp:<id>` with a `--rollback` line.

Never edit a changeset that has run anywhere (Liquibase checks a checksum and stops). Add `changes/002-....sql`
and include it in the master file. Liquibase records what ran in the `databasechangelog` table.
Hibernate only validates the schema (`ddl-auto: validate`).

### Driver sign-up and approval

1. Rider account (phone + code, first and last name) → `POST /v1/driver` → driver profile **PENDING**.
2. Add a vehicle and upload 5 documents: `LICENSE`, `INSURANCE`, `REGISTRATION` (each with `expiresOn`),
   `VEHICLE_PHOTO` (plate visible) and `PROFILE_PHOTO`. Files: JPEG, PNG or PDF (photos JPEG/PNG), 10 MB max.
   A new upload of the same type replaces the old one.
3. An admin approves or rejects each document, then approves the driver. Approval is refused (409) until every
   document is approved and current and a vehicle exists. A rejected driver who uploads again goes back to PENDING.

Files are saved in the `uploads/` folder (`app.storage.local-dir`) for now; S3 replaces it before launch.

### Database schema

The service keeps its tables in its own schema, **`accounts`**, inside the shared `rideapp` database
(`app.database.schema`). It creates the schema on startup, and Liquibase keeps its history there too.
Other services get their own schema (`trips`, `payments`, ...). If you ran the service before this change,
your old tables are still in `public` and can be dropped.

### Calling other services

Use `ServiceClientFactory.create(baseUrl)`: 2 s connect / 5 s read timeouts, the request id passed on,
one log line per call, and up to 3 tries for GET calls only (`app.http-client`).

### Making an admin (for now)

Until auth and an admin sign-up exist, log in once with the admin's phone, then in the database:

```sql
UPDATE users SET role = 'ADMIN' WHERE phone = '+14795550123';
```

Admin endpoints check that the `X-User-Id` user has role ADMIN; anyone else gets 403.

## Next

- Background checks (Checkr)
- Real SMS (Twilio Verify)
- S3 for document files
- Auth back in (lib-auth)
