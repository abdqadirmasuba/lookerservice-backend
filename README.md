# LookerService backend

One Spring Boot application made of separate modules, with one Postgres database.

## Run it

You need Java 25 and Postgres running on port 5432.

First time only:

1. Create two databases, `lookerservice` for development and `lookerservice_test` for tests.
2. Copy `.env.example` to `.env` and fill in your Postgres login. Git ignores `.env`.

| Task | Command |
|---|---|
| Start the app | `./gradlew bootRun` |
| Run all tests | `./gradlew test` |
| Run only the module rules (no database needed) | `./gradlew :app:test --tests "*ModuleBoundaryTests"` |

The app creates the schemas and tables when it starts. Docker is for production only and is not set up yet.

- Health: http://localhost:8080/actuator/health
- API docs: http://localhost:8080/swagger-ui.html

On the server, set `SPRING_PROFILES_ACTIVE=prod`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `TOKEN_SECRET` (at least 32 random characters), `SMTP_USER`, `SMTP_PASSWORD`, `SMTP_FROM` and `GOOGLE_CLIENT_IDS`.

## Layout

```
app/          Starts the application; holds configuration and whole-app tests
modules/      Business modules, one Gradle subproject each
platform/     Helpers shared by all modules, one Gradle subproject each
buildSrc/     Build settings shared by all subprojects
```

| Layer | Modules |
|---|---|
| Reach and reporting | `discovery`, `insights` |
| Trust, contact and money | `vetting` → `billing`, `engagement` |
| Providers | `offering` → `provider` → `membership` |
| Foundations | `identity`, `staff`, `catalog`, `geo`, `media` |

`platform` is not a module, only the folder that holds the helpers. A module may use any of them, and names the ones it uses in its `build.gradle.kts`, such as `implementation(project(":security"))`.

| Helper | What it does |
|---|---|
| `events` | Events outbox |
| `notifications` | Email, WhatsApp, push and in-app messages. There is no SMS; phone numbers are reached on WhatsApp |
| `audit` | Audit log |
| `jobs` | Scheduled work |
| `settings` | Settings staff can change |
| `ratelimits` | Limits on sign-in, codes, contacts and search |
| `security` | Access tokens, who is signed in, which paths are open |
| `errors` | One error format for the whole API |

Modules and helpers have the same structure. A helper's package is `com.lookerservice.platform.<name>`, and its schema is just `<name>`.

```
modules/identity/
  build.gradle.kts                    Helpers and modules it may call
  src/main/java/com/lookerservice/identity/
    IdentityApi.java                  The interface other modules call
    models/                           Types used in that interface, and the events it publishes
    internal/                         Private to the module
      IdentityApiImpl.java            Passes each call to a use case
      usecase/                        The logic: one class per use case, each with an execute method
      domain/                         The types and rules the logic works with
      persistence/                    Repositories, the only code that talks to the database
      web/                            Controllers, with their requests and responses
  src/main/resources/db/migration/identity/   Its Flyway files: V1__name.sql, V2__name.sql
```

Each class has its own file. A module with many use cases groups them in folders, such as `usecase/signin`. A module has only the folders it needs, and can add one for something that fits nowhere else, such as `sender` in `notifications` or `config` in `security`.

## Paths

| Path | Who can call it |
|---|---|
| `/api/public/**` | Everyone |
| `/api/**` | Signed-in users |
| `/api/admin/**` | Staff; add `@PreAuthorize("hasAuthority('catalog.write')")` for the permission |

Use `SecurityApi.currentAccount()` to know who is calling. A user token never opens an admin path.

## Sign-in

The website and the mobile app use the same endpoints under `/api/public/identity`.

- **Email or phone:** `sign-up`, then `sign-up/confirm` with the code. Codes go by email, or by WhatsApp for a phone number.
- **Google:** the website or app gets an ID token from Google itself and sends it to `google`. List every client ID (website, Android, iOS) in `GOOGLE_CLIENT_IDS`. For a new person the answer is `consent_required` until both consents are sent.
- **Staying signed in:** access tokens last 15 minutes. Send the refresh token to `refresh` to get new ones; each refresh token is used once. The app keeps it in secure storage. The website keeps it in an HttpOnly cookie on its own server, never in browser storage.

## Errors

Throw `ApiException`, for example `ApiException.notFound("provider_not_found", "This provider does not exist.")`. Every error has the same shape, and clients react to `code`:

```json
{"status": 404, "title": "Not Found", "detail": "This provider does not exist.", "code": "provider_not_found"}
```

Failed validation has the code `validation_failed` and a `fields` list.

## Using the platform helpers

| Need | Use |
|---|---|
| Record a change | `AuditApi.record("provider.suspended", "provider", id, before, after)`, in the same transaction |
| Limit attempts | `RateLimitsApi.check(new RateLimit("identity.sign-in", 10, Duration.ofMinutes(15)), ip)` |
| Let staff change a value | Declare a `Setting` bean, read it with `SettingsApi` |
| Send a message | `NotificationsApi.email(...)`, `.whatsapp(...)`, `.push(...)`, `.inApp(...)` |
| Run something on a schedule | Spring's `@Scheduled` |

Emails go through Brevo when `.env` has `SMTP_USER` and `SMTP_PASSWORD`; without them they are written to the log. WhatsApp and push messages are written to the log for now. Production does not start until every channel can really send.

Mark tests that need the database with `@IntegrationTest`. Their changes are undone afterwards.

## Database code

Write tables as Flyway files, without a schema name. The build reads those files and generates jOOQ classes into `<package>.internal.persistence.db`; no database is needed for that. Use `varchar` instead of `text`: Postgres treats them the same, but the generator cannot index `text`. Never edit a file that has already run; add a new one. If the generator cannot read some Postgres-only SQL, put it between `-- [jooq ignore start]` and `-- [jooq ignore stop]`. Flyway still runs it.

## Rules

1. A module calls only modules in the layers below it. Gradle enforces this: a call upwards does not compile.
2. Outside code never uses the `internal` folder of a module or helper, and only `persistence` talks to the database. `ModuleBoundaryTests` fails otherwise.
3. When a lower module needs a higher one to react, it publishes an event from its `models` folder.
4. Each module and helper has its own schema. No SQL, join or foreign key reaches into another one's schema. This one is checked in code review, not by a test.
5. Platform helpers never call a module. They may call each other.
6. Event listeners must cope with receiving the same event twice.

To add a module or helper, mark its package with `@ApplicationModule`, then add it to `settings.gradle.kts` and to `ModuleMigrations.SCHEMAS`.
