# Job Application Tracker API

A REST API for keeping track of the jobs you apply to. Each user registers, signs in with a JWT, and manages
their own applications: company, position, status, date and notes.

## Tech stack

Java 17, Spring Boot 3.5, Spring Security with JWT, Spring Data JPA, PostgreSQL 16, Flyway, Maven, Testcontainers

## Running locally

You need JDK 17 or later and Docker.

```bash
git clone https://github.com/Abdel-MN/job-application-tracker.git
cd job-application-tracker

cp .env.example .env          # then set JWT_SECRET, e.g. with: openssl rand -hex 32
docker compose up -d --wait   # starts PostgreSQL
./mvnw spring-boot:run
```

The API listens on `http://localhost:8080`. Flyway creates the schema on first start.

## Endpoints

All paths start with `/api/v1`. Everything except registration and login needs an
`Authorization: Bearer <token>` header.

| Method | Path                 | Description                                        |
|--------|----------------------|----------------------------------------------------|
| POST   | `/auth/register`     | Create an account and receive a token              |
| POST   | `/auth/login`        | Sign in and receive a token                        |
| POST   | `/applications`      | Add an application                                 |
| GET    | `/applications`      | List applications, newest first                    |
| GET    | `/applications/{id}` | Get one application                                |
| PUT    | `/applications/{id}` | Replace an application                             |
| DELETE | `/applications/{id}` | Delete an application                              |
| GET    | `/applications/stats`| Total number of applications and count per status  |

The list accepts `status` (`APPLIED`, `INTERVIEW`, `OFFER` or `REJECTED`), `page`, `size` and `sort`, for example
`/applications?status=INTERVIEW&size=10&sort=companyName,asc`.

### Example

```bash
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name": "Ada", "email": "ada@example.com", "password": "correct-horse-battery"}'

curl -X POST http://localhost:8080/api/v1/applications \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"companyName": "Acme", "position": "Junior Java Developer", "status": "APPLIED", "appliedDate": "2026-01-10"}'

curl http://localhost:8080/api/v1/applications/stats -H "Authorization: Bearer $TOKEN"
```

```json
{"total": 1, "byStatus": {"APPLIED": 1, "INTERVIEW": 0, "OFFER": 0, "REJECTED": 0}}
```

## Design notes

- **Ownership is part of every query.** An application that belongs to someone else returns 404, the same as one
  that does not exist, so ids reveal nothing.
- **Tokens are stateless.** They are signed with HS256, expire after one hour and carry only the user's id. There is
  no revocation or refresh token.
- **Flyway owns the schema.** Hibernate only validates that the entities match it.
- **Errors share one format**, [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) problem details, including
  per-field messages for invalid input.

## Tests

```bash
./mvnw verify
```

The integration tests send requests through the full application against a real PostgreSQL container, so Docker must
be running.

## Production profile

Run with `SPRING_PROFILES_ACTIVE=prod` and provide `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` and `JWT_SECRET` as
environment variables.
