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

On the server, set `SPRING_PROFILES_ACTIVE=prod`, `DB_URL`, `DB_USERNAME` and `DB_PASSWORD`.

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
| Trust, contact and money | `vetting`, `engagement`, `billing` |
| Providers | `offering` → `provider` → `membership` |
| Foundations | `identity`, `staff`, `catalog`, `geo`, `media` |

`platform` is not a module, only the folder that holds the helpers. Every module may use them.

| Helper | What it does |
|---|---|
| `events` | Events outbox |
| `notifications` | SMS, push and email |
| `audit` | Audit log |
| `jobs` | Scheduled work |
| `settings` | Settings staff can change |
| `ratelimits` | Limits on sign-in, codes, contacts and search |

Modules and helpers have the same structure. A helper's package is `com.lookerservice.platform.<name>`, and its schema is just `<name>`.

```
modules/geo/
  build.gradle.kts                          Modules it may call
  src/main/java/com/lookerservice/geo/
    api/                                    What other modules may use, including events
    internal/                               Everything else
  src/main/resources/db/migration/geo/      Its Flyway files: V1__name.sql, V2__name.sql
```

## Rules

1. A module calls only modules in the layers below it. Gradle enforces this: a call upwards does not compile.
2. Outside code uses only the `api` package of a module or helper. `ModuleBoundaryTests` fails otherwise.
3. When a lower module needs a higher one to react, it publishes an event from its `api` package.
4. Each module and helper has its own schema. No SQL, join or foreign key reaches into another one's schema. This one is checked in code review, not by a test.
5. Platform helpers never call a module.
6. Event listeners must cope with receiving the same event twice.

To add a module or helper, mark its package with `@ApplicationModule`, then add it to `settings.gradle.kts` and to `ModuleMigrations.SCHEMAS`.
