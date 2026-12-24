# svc-account-service

Accounts: riders, drivers, admins and driver onboarding.

Java 21 · Spring Boot 4 · Gradle · PostgreSQL · Flyway · JWT

## What it does today

| Endpoint | Auth | What it does |
|---|---|---|
| `POST /v1/auth/otp/send` | open | Text a 6-digit login code to a US phone number |
| `POST /v1/auth/otp/verify` | open | Check the code → access + refresh tokens. Creates the account on first login (`newUser: true`) |
| `POST /v1/auth/refresh` | open | Swap a refresh token for new tokens (each refresh token works once) |
| `POST /v1/auth/logout` | open | Revoke a refresh token |
| `GET /v1/profile` | token | The signed-in user, with driver info if they drive |
| `PATCH /v1/profile` | token | Set name (finishes sign-up) and/or email |
| `GET/POST /v1/saved-places`, `DELETE …/{id}` | token | Home, Work and other shortcuts (max 10) |
| `POST /v1/driver` | token | Apply to drive (`{"plan":"PRO"}` or COMMISSION) |
| `PUT /v1/driver/plan` | token | Switch plan |
| `GET/POST /v1/vehicles` | token | A driver's cars |
| `GET /actuator/health` | open | Health check |

Errors are problem JSON: `{"status":400,"detail":"That code isn't right. 4 tries left."}`

### Login rules

- Codes: 6 digits, valid 5 minutes, 5 wrong tries, one new code per 30 seconds, max 5 per hour per phone. Only a hash is stored.
- Access token: JWT (HS256), 15 minutes, `sub` = user id, `role` = RIDER / DRIVER / ADMIN. Other services check it with the same `JWT_SECRET`.
- Refresh token: random, 30 days, stored as a hash, replaced on every use. If an old one is reused, all of that user's sessions end.
- **No SMS is sent yet** (`LoggingSmsSender`). With the `local` profile the code is returned as `devCode` in the response.

## Run it locally

**One-time setup:** security comes from our shared library [lib-auth](https://github.com/jmodadug/lib-auth), which Gradle downloads from GitHub Packages. GitHub asks for a token even for downloads: create a classic token with `read:packages` and add it to `~/.gradle/gradle.properties` (your home folder, never the project):

```
gpr.user=jmodadug
gpr.key=<token>
```

You need JDK 21 and a running PostgreSQL with an `accounts` database. Gradle comes with the project (`./gradlew`).
Defaults are `localhost:5432`, user and password `accounts`; set `DB_URL`, `DB_USER`, `DB_PASSWORD` to use your own.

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
| `account-service-db-scripts` | Flyway migrations (`db/migration`) |
| `account-service` | The Spring Boot app |

## Code layout (account-service)

```
com.rideapp.account
├── config        Spring config: security, JWT, OTP settings, Clock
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

`model` (requests, responses, TokenPair) and `enums` live in `account-service-contract`.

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

| Variable | Default | Notes |
|---|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | localhost:5432/accounts | |
| `JWT_SECRET` | dev-only value | **Set in every real environment**, 32+ characters, same value in all services |
| `OTP_PEPPER` | dev-only value | Secret mixed into code hashes |
| `OTP_EXPOSE_CODE` | false | Dev only: return the code in the response |
| `PORT` | 8081 | |

## Database

Flyway migrations live in `src/main/resources/db/migration`. Never edit one that has run anywhere;
add the next `V2__...sql` instead. Hibernate only validates the schema (`ddl-auto: validate`).

## Next

- Driver documents upload + admin approval (tables already exist)
- Background checks (Checkr)
- Real SMS (Twilio Verify)
- Admin endpoints (search, suspend)
