# Research Board

A standalone site where students find and apply to research positions, and faculty post them and review applicants. It was split out of CourseConnect.

| Part | Stack |
|---|---|
| `web/` | Next.js (App Router), React, MUI, TanStack Query |
| `api/` | Spring Boot 4 (Java 21) REST API, Spring Security resource server, JPA |
| Database | PostgreSQL 16, schema managed by Flyway (`api/src/main/resources/db/migration`) |
| Auth | Firebase Auth in the board's **own** Firebase project, separate from CourseConnect's. Roles (STUDENT, FACULTY, ADMIN) live in Postgres. |

## Deploying

Production runs on Cloud Run (API), Cloud SQL (Postgres), Vercel (web) and a dedicated Firebase project (sign-in). See [docs/launch.md](docs/launch.md) for the first launch, releases and rollback.

## Key rules
- **One application per user per listing.** The database enforces it (`uq_application_listing_applicant`), and the API returns `409` on a second attempt. Students can't re-apply.
- **Faculty accounts need admin approval.** A faculty sign-up creates a pending `faculty_request`, and the account can't post until an admin approves it.

## API

All endpoints are under `/api/v1` and need a Firebase ID token (`Authorization: Bearer …`), except `GET /departments` and `GET /meta/options`. Errors are RFC 7807 `ProblemDetail` bodies with a machine-readable `code` (for example `already-applied`, `request-pending` or `validation`, plus an `errors` map of fields). The full spec is at `/swagger-ui.html`.

| Area | Endpoints |
|---|---|
| Listings | `GET /listings?department=&level=&term=&q=&page=&size=`, `GET/PUT/DELETE /listings/{id}`, `POST /listings` (faculty) |
| Applications | `POST /listings/{id}/applications` (students, once), `GET /listings/{id}/applications` and `PATCH /applications/{id}/status` (the listing's faculty), `GET /me/applications` |
| Profile | `GET/PATCH /me` |
| Faculty approval | `POST/GET /me/faculty-request`, `GET /admin/faculty-requests[?status=]`, `GET /admin/faculty-requests/pending-count`, `POST /admin/faculty-requests/{id}/approve\|deny` |
| Users (admin) | `GET /admin/users?q=&role=`, `PATCH /admin/users/{id}/role` |

## Local development

Requires JDK 21, Node 20 and Docker.

```bash
cp .env.example .env            # fill in the Firebase web config
docker compose up --build       # db, mailpit, api, web
```

- Web: http://localhost:3000
- API docs: http://localhost:8080/swagger-ui.html
- Caught emails: http://localhost:8025

To run just the API against a throwaway database (no Docker needed): `cd api && ./gradlew bootTestRun`.

To run the parts on their own instead:

```bash
docker compose up db mail                     # just Postgres and Mailpit
cd api && ./gradlew bootRun                   # API on :8080
cd web && cp .env.example .env.local && npm install && npm run dev   # web on :3000
```

If your default `java` is older than 17, point Gradle at JDK 21: `JAVA_HOME=/path/to/jdk-21 ./gradlew ...`.

## Running locally without a Firebase project

The quickest way is one command from the repo root, which starts all three pieces below and stops them on Ctrl+C:

```bash
./dev.sh
```

To start them yourself instead:

The Firebase Auth emulator stands in for Firebase. It uses the `demo-research-board` project, and Firebase reserves `demo-` ids for emulator-only use:

```bash
firebase emulators:start --only auth                      # from the repo root
cd api && FIREBASE_PROJECT_ID=demo-research-board BOOTSTRAP_ADMIN_EMAIL=admin@test.edu \
  ./gradlew bootTestRun --args='--spring.profiles.active=emulator'
cd web && NEXT_PUBLIC_FIREBASE_API_KEY=fake-api-key NEXT_PUBLIC_FIREBASE_PROJECT_ID=demo-research-board \
  NEXT_PUBLIC_FIREBASE_AUTH_EMULATOR_HOST=127.0.0.1:9099 npm run dev
```

The API's `emulator` profile accepts the emulator's unsigned tokens. It refuses to start with any project id that doesn't begin with `demo-`, so it can't be turned on against real users.

## Tests

```bash
cd api && ./gradlew test         # real Postgres: Testcontainers with Docker, embedded Postgres binaries without
cd web && npm run build
cd web && npx playwright test    # e2e: starts the emulator, API and web app (or reuses running ones)
```

The end-to-end tests cover:
- a student searching, applying once and tracking the application;
- a faculty sign-up waiting for admin approval, then posting a position and approving an applicant;
- a denied faculty request showing its reason and being sent again.
