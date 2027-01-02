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

On the server, set `SPRING_PROFILES_ACTIVE=prod`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `TOKEN_SECRET` (at least 32 random characters), `SMTP_USER`, `SMTP_PASSWORD`, `SMTP_FROM`, `GOOGLE_CLIENT_IDS`, `SECOND_FACTOR_KEY` (at least 32 random characters; never change it later), `ADMIN_PORTAL_URL`, the four `R2_` values of the production bucket (see [Files](#files)) and, for the first start, `FIRST_STAFF_EMAIL`.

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

Each class has its own file. A module with many use cases groups them in folders, such as `usecase/signin`. A module has only the folders it needs, and can add one for something that fits nowhere else, such as `sender` in `notifications`, `config` in `security`, or `listener` for events of other modules.

## Paths

| Path | Who can call it |
|---|---|
| `/api/public/**` | Everyone |
| `/api/**` | Signed-in users |
| `/api/admin/**` | Staff; add `@PreAuthorize("hasAuthority('catalog.write')")` for the permission. `/api/admin/me` needs none |

Use `SecurityApi.currentAccount()` to know who is calling. A user token never opens an admin path.

## Sign-in

The website and the mobile app use the same endpoints under `/api/public/identity`.

- **Email or phone:** `sign-up`, then `sign-up/confirm` with the code. Codes go by email, or by WhatsApp for a phone number.
- **Google:** the website or app gets an ID token from Google itself and sends it to `google`. List every client ID (website, Android, iOS) in `GOOGLE_CLIENT_IDS`. For a new person the answer is `consent_required` until both consents are sent.
- **Staying signed in:** access tokens last 15 minutes. Send the refresh token to `refresh` to get new ones; each refresh token is used once. The app keeps it in secure storage. The website keeps it in an HttpOnly cookie on its own server, never in browser storage.

## Staff

Staff accounts have nothing to do with user accounts. The admin portal signs in under `/api/public/staff`.

- **First super admin:** put their email in `FIRST_STAFF_EMAIL` and start the app. They get an invitation by email. Super admins invite everyone else.
- **Joining:** the link opens `<portal>/invitation#token=...`. Send the token to `invitation` to get the QR code for an authenticator app, then send the token, a password and a code to `invitation/accept`. The answer holds 8 recovery codes, shown once.
- **Signing in:** `sign-in` with email and password, then `sign-in/confirm` with a code from the app or a recovery code. A session ends after 12 hours. Keep the tokens in memory only.
- **Forgotten password:** `password-reset` emails a link to `<portal>/reset-password#token=...`; `password-reset/confirm` also needs a code.
- **Lost phone and recovery codes:** another staff member uses `reset-access`, and the person joins again.

A role is a list of permissions. To add a permission, declare it as a bean in the module that checks it, and staff can then choose it for a role:

```java
@Bean
Permission catalogWrite() {
	return new Permission("catalog.write", "Change services and categories");
}
```

The super admin role always has every permission. Nobody can give, or take away, more than they have themselves, and nobody can change their own roles. Permissions are inside the access token, so a change takes up to 15 minutes to reach someone who is signed in. Use `StaffApi.hasPermission` where it must count at once.

## Places and services

- **Places** (`geo`): districts, and areas inside them. `GET /api/public/geo/districts` lists them, and `POST /api/public/geo/nearest-area` turns a map pin into an area. Places are switched off, never deleted.
- **Services** (`catalog`): groups, and services inside them. `GET /api/public/catalog` lists them with their synonyms. Services are retired or merged, never deleted, and other modules react to `ServiceRetired` and `ServiceMerged`.
- The launch places and services come from the first migration. From then on, staff change them in the admin portal.

## Files

Photos, videos and documents (`media`) are kept in Cloudflare R2. The app starts without R2, but uploads answer `media_not_set_up` until the slots in `.env` are filled in.

**Uploading**, for the website and the mobile app:

1. Ask for the links: `POST /api/media/uploads`, with up to 10 files.

   ```json
   {"files": [{"purpose": "SERVICE_PHOTO", "contentType": "image/jpeg", "sizeBytes": 2481033}]}
   ```

   The answer holds, for each file in the same order, a `mediaId`, an `uploadUrl` that works for 15 minutes, and `headers`.
2. Send each file to its `uploadUrl` with a `PUT` request and exactly those `headers`. It goes straight to R2.
3. Send the other data to its own endpoint, such as the one that saves a service, together with the media ids. This closes the upload: the files are checked, kept and saved with that data. When a file is refused, the error holds its `mediaId`, and only that file has to be sent again.

A file that is never saved with anything is deleted after a day.

| Purpose | Folder | Files | At most | Who can see it |
|---|---|---|---|---|
| `PROFILE_PHOTO` | `images/profiles/` | JPEG, PNG | 10 MB; shrunk to 1600 pixels | Everyone |
| `SERVICE_PHOTO` | `images/services/` | JPEG, PNG | 10 MB; shrunk to 1600 pixels | Everyone |
| `SERVICE_VIDEO` | `videos/services/` | MP4 | 50 MB and 60 seconds | Everyone |
| `VETTING_DOCUMENT` | `documents/vetting/` | JPEG, PNG, PDF | 10 MB | Only through `MediaApi.openDocument`: a link for 5 minutes, written to the audit log |

Inside each folder there is one for the year and one for the month, such as `images/services/2027/01/`. Files that are not checked yet wait in `uploads/`. The table `media.media_file` says who uploaded a file and what it belongs to.

**Showing** a photo or video: use the `url` that comes with it, `/api/public/media/{mediaId}`, after the address of this API. It never changes, and leads the browser to the file. The bucket has no public address, because it also holds documents.

**In another module**, call `MediaApi.receive` before the transaction and `MediaApi.attach` inside it. To add a purpose, add it to `MediaPurpose` and give it a folder in `StorageFolder`.

Shrinking a photo also removes the place where it was taken. Videos are kept as they are, so a phone may have stored a place inside them. iPhone photos (HEIC) and videos (MOV) must be converted by the website or app first.

**Setting up R2.** There are two buckets: one for tests and one for production. Do these steps for each, in the Cloudflare dashboard under R2 object storage:

1. Create the bucket, such as `lookerservice-test` or `lookerservice-production`, without choosing a jurisdiction. Put its name in `R2_BUCKET`. Never turn on public access.
2. Settings, CORS policy: let the website upload. List the addresses of the website for that environment:

   ```json
   [{"AllowedOrigins": ["http://localhost:3000"], "AllowedMethods": ["PUT"], "AllowedHeaders": ["Content-Type"], "MaxAgeSeconds": 3600}]
   ```

3. Settings, Object lifecycle rules: delete objects with the prefix `uploads/` after 1 day. These are uploads that were never finished.
4. API Tokens, Manage: create a token with **Object Read & Write** for only this bucket. Put its values in `R2_ACCESS_KEY_ID` and `R2_SECRET_ACCESS_KEY`; the secret is shown once. Put your Cloudflare account ID in `R2_ACCOUNT_ID`.

The values of the test bucket go in `.env` on your computer. Those of the production bucket are set only on the server, so nobody can change real files by accident. `./gradlew test` uses neither: it keeps files in memory.

## Providers

An individual or a business is a **provider**, and can be listed. A **company** is a brand above one or more businesses. Registering a company also creates its first business.

Who owns what is kept in `membership`. An account owns one individual, one business or one company. The owner of a company manages all its businesses. Co-managers and workers come later.

**Registering**, for the website and the mobile app. Each step is saved on its own, so people can continue later on another device.

| Step | Endpoint |
|---|---|
| Start, with the kind, name, description and logo | `POST /api/providers`; the person needs a first and a last name |
| See what they own, and what is still `missing` | `GET /api/providers/mine` |
| Name, description, logo | `PUT /api/providers/{id}/introduction` |
| Company names, description, logo | `PUT /api/companies/{id}` |
| Area, address, map pin, how far they travel | `PUT /api/providers/{id}/location` |
| Working days | `PUT /api/providers/{id}/hours` |
| Contacts | `PUT /api/providers/{id}/contacts` |
| See the page as clients will | `GET /api/providers/{id}/preview` |
| Throw away a draft | `DELETE /api/providers/mine`, only before the first review |

**Status:** draft, in review, then listed, rejected or changes requested. Only a listed provider has a public page, at `GET /api/public/providers/{slug}`. A business under a company is listed once both are approved. `GET /api/public/companies/{slug}` works while at least one business is listed.

- **Hidden:** a listed provider disappears while there is a hold on it: paused by the owner (`pause`, `resume`), suspended by staff, or an unpaid fee. It returns when no hold is left.
- **Changes after approval** are live at once, except a new name or place. That waits for a review as `requestedChange` while the old one stays visible. During a review, the name and place cannot change.
- **Private:** the public page only says which kinds of contacts exist. It never shows the contacts, a company's legal name, or the address and pin of an individual.
- **Phone numbers in a name or description** are flagged. Staff find them with `GET /api/admin/providers?flagged=true`.
- **Deleted accounts:** the provider closes, and its name, contacts and place are erased.

**In another module:** use `ProviderApi`. `vetting` calls `submit`, `approve`, `requestChanges`, `reject`, `approveChange` and `refuseChange`; `billing` calls `placeHold` and `liftHold`. Listen to `ProviderListed`, `ProviderUpdated`, `ProviderHidden`, `ProviderClosed` and `ChangeRequested`.

## What a provider sells

The services of a provider, with their prices, photos and videos, are in `offering`.

| Step | Endpoint |
|---|---|
| Pick services from the catalog | `POST /api/providers/{id}/services` with `{"serviceIds": [...]}` |
| Suggest one that is missing | `POST /api/providers/{id}/service-suggestions` |
| Fill in the details | `PUT /api/providers/{id}/services/{offeredServiceId}` |
| See them all, or remove one | `GET /api/providers/{id}/services`, `DELETE /api/providers/{id}/services/{offeredServiceId}` |
| What clients see | `GET /api/public/providers/{id}/services` |

The details are saved together, after the files were uploaded (see [Files](#files)):

```json
{
  "description": "Taps, pipes and toilets",
  "price": {"type": "RANGE", "from": 20000, "to": 80000, "unit": "JOB"},
  "active": true,
  "portfolio": [{"mediaId": "...", "kind": "PHOTO", "caption": "A new sink"}]
}
```

- **Prices** are whole Ugandan shillings: `FIXED` and `STARTING_FROM` have only `from`, `RANGE` has both, and `ON_REQUEST` has none. Every change is written to the audit log.
- **Photos and videos:** `portfolio` is the whole list in the right order, also with the files that were saved before. A file that is left out is removed. At most 10 for each service, of which 2 videos.
- **Trade permits:** a service that needs one is hidden until staff approve the permit. The other services stay visible. When an approved provider adds such a service, `PermitNeeded` is published.
- **Phone numbers** in a description or caption are flagged. Staff find them with `GET /api/admin/offering/flagged`.
- **Changes in the catalog:** a merged service moves to the one that replaced it, with its photos. A retired service is hidden, but nothing is deleted.

**In another module:** use `OfferingApi`. `vetting` calls `approvePermit` and `refusePermit`. Listen to `ServicesChanged` and `PermitNeeded`.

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
