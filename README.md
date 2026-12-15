# Research Board

A standalone site where students find and apply to research positions, and faculty post them and review applicants. It was split out of CourseConnect.

| Part | Stack |
|---|---|
| `web/` | Next.js (App Router), React, MUI, TanStack Query |
| `api/` | Spring Boot 4 (Java 21) REST API, Spring Security resource server, JPA |
| Database | PostgreSQL 16, schema managed by Flyway (`api/src/main/resources/db/migration`) |
| Auth | Firebase Auth in the board's **own** Firebase project, separate from CourseConnect's. Roles (STUDENT, FACULTY, ADMIN) live in Postgres. |

## Key rules
- **One application per user per listing.** The database enforces it (`uq_application_listing_applicant`), and the API returns `409` on a second attempt. Students can't re-apply.
- **Faculty accounts need admin approval.** A faculty sign-up creates a pending `faculty_request`, and the account can't post until an admin approves it.

## Local development

Requires JDK 21, Node 20 and Docker.

```bash
cp .env.example .env            # fill in the Firebase web config
docker compose up --build       # db, mailpit, api, web
```

- Web: http://localhost:3000
- API docs: http://localhost:8080/swagger-ui.html
- Caught emails: http://localhost:8025

To run the parts on their own instead:

```bash
docker compose up db mail                     # just Postgres and Mailpit
cd api && ./gradlew bootRun                   # API on :8080
cd web && cp .env.example .env.local && npm install && npm run dev   # web on :3000
```

If your default `java` is older than 17, point Gradle at JDK 21: `JAVA_HOME=/path/to/jdk-21 ./gradlew ...`.

## Tests

```bash
cd api && ./gradlew test   # the Postgres tests use Testcontainers and are skipped when Docker isn't running
cd web && npm run build
```
