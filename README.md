# Spring Boot Ticket Microservice

A support-ticket microservice built with **Spring Boot 3.3.5 and Java 17** — a real, working
REST API with layered architecture (controller → service → repository), status-transition
rules, bean validation, filtering/pagination, and a global exception handler.

Built December 2026 as a hands-on Spring Boot / Java microservices project (gap-closing
project for the Infosys Specialist Programmer (Trainee) role, which asks for Java
microservices with Spring Boot).

## What it does

| Endpoint | Description |
|---|---|
| `POST /api/tickets` | Create a ticket (201). Validates title, description, reporter email. |
| `GET /api/tickets` | List tickets, newest first. Optional filters `?status=&priority=&category=`, pagination `?page=&size=`. |
| `GET /api/tickets/{id}` | One ticket (404 if missing). |
| `PUT /api/tickets/{id}` | Full update of editable fields (title, description, email, priority, category). Status is never set here. |
| `PATCH /api/tickets/{id}/status` | Status transition, rules enforced (400 on an illegal move). |
| `DELETE /api/tickets/{id}` | Delete (204). |
| `GET /api/tickets/stats` | Counts by status + total. |

### Status-transition rules

```
OPEN        -> IN_PROGRESS, CLOSED
IN_PROGRESS -> RESOLVED, OPEN (reopen)
RESOLVED    -> CLOSED, IN_PROGRESS (reopen)
CLOSED      -> terminal, no outgoing transitions
```

Moving to the ticket's current status is a no-op and is allowed. Every illegal move
returns `400` with `{"error": "Bad Request", "message": "Invalid status transition: ..."}`
and leaves the ticket unchanged.

### Stack

- Spring Boot 3.3.5, Java 17, Maven
- Spring Web (REST), Spring Data JPA, Bean Validation
- **MySQL 8 (primary)** via Hibernate — `mysql-connector-j`, explicit
  `MySQLDialect`, `spring.jpa.properties.hibernate.*` settings, explicit
  `@EntityScan` / `@EnableJpaRepositories` wiring (`JpaConfig`), and a
  `MySQL`-profile data seeder (`MySqlDataSeeder`) that logs the Hibernate
  `SessionFactory` and dialect at startup. See "Run it (MySQL)" below.
- H2 in-memory database as a fallback (default profile, used by the test suite)

## Run it (MySQL — primary, verified)

```bash
# 1. Install MySQL 8 and create the database + local-dev user:
mysql -u root -e "CREATE DATABASE IF NOT EXISTS ticketsdb CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci; CREATE USER IF NOT EXISTS 'tickets'@'localhost' IDENTIFIED BY 'tickets_dev'; GRANT ALL PRIVILEGES ON ticketsdb.* TO 'tickets'@'localhost'; FLUSH PRIVILEGES;"

# 2. Run with the mysql profile:
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
# or: mvn package && java -jar target/spring-boot-ticket-microservice-1.0.0.jar --spring.profiles.active=mysql
```

Credentials come from the environment with local-dev-only defaults
(`MYSQL_URL`, `MYSQL_USER`, `MYSQL_PASSWORD`; defaults `tickets` /
`tickets_dev` on `localhost:3306/ticketsdb`). These are **local-dev-only
values, never production secrets** — override them via env vars in any real
environment. On first start against an empty table the service seeds 5 sample
tickets (see `MySqlDataSeeder`).

**Sandbox note:** in this environment the JVM must run with
`-Djava.net.preferIPv4Stack=true` or MySQL Connector/J fails during the
handshake (`Packet for query is too large`) — the sandbox resolves
`localhost` to `::1` and the connection hits a non-MySQL listener. The JDBC
URL therefore uses `127.0.0.1` instead of `localhost`. On a normal machine
both work and the flag is unnecessary.

Verified 11 Dec 2026 against a real local MySQL 8.0.46 server: the service
started on the `mysql` profile, the seeder logged
`JPA provider: Hibernate SessionFactory [...], dialect [org.hibernate.dialect.MySQLDialect]`,
seeded 5 tickets, `GET /api/tickets/stats` returned
`{"IN_PROGRESS":0,"TOTAL":5,"CLOSED":0,"RESOLVED":0,"OPEN":5}`, and a
`POST /api/tickets` round-trip (id 6) was confirmed in MySQL itself
(`SELECT COUNT(*) FROM ticketsdb.tickets` → 6 rows).

## Run it (H2 fallback)

```bash
mvn spring-boot:run
# or: mvn package && java -jar target/spring-boot-ticket-microservice-1.0.0.jar
```

The API listens on `http://localhost:8080`. The H2 console is at
`http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:mem:ticketsdb`, user `sa`, no password).

## Try it

```bash
# Create a ticket
curl -X POST localhost:8080/api/tickets \
  -H 'Content-Type: application/json' \
  -d '{"title":"Login page returns 500","description":"Users see a 500 after submitting the login form.","reporterEmail":"user@example.com","priority":"HIGH","category":"billing"}'

# List open high-priority tickets
curl 'localhost:8080/api/tickets?status=OPEN&priority=HIGH'

# Move it to IN_PROGRESS
curl -X PATCH localhost:8080/api/tickets/1/status \
  -H 'Content-Type: application/json' \
  -d '{"status":"IN_PROGRESS"}'

# Illegal move (OPEN -> RESOLVED is rejected with 400) — try on a fresh ticket
curl -X PATCH localhost:8080/api/tickets/2/status \
  -H 'Content-Type: application/json' \
  -d '{"status":"RESOLVED"}'

# Stats
curl localhost:8080/api/tickets/stats
```

## Tests

```bash
mvn test
```

**27 tests, all passing** (verified 5 Dec 2026):

- `TicketControllerIntegrationTest` — 18 MockMvc tests against the real Spring context
  and H2: create (201 + defaults), validation errors (blank title, bad email, missing
  description → 400 with field errors), get / 404, list filters, pagination, update,
  full lifecycle `OPEN → IN_PROGRESS → RESOLVED → CLOSED`, illegal transitions
  (`OPEN → RESOLVED`, reopening a `CLOSED` ticket → 400, state unchanged), unknown
  status value → 400, delete (204 then 404), stats.
- `TicketServiceTest` — 9 service-level tests of the transition rules against the real
  JPA repository: reopen paths, same-status no-op, illegal moves, not-found, stats,
  delete.

## Docker

A multi-stage `Dockerfile` is included (builds the jar with Maven, runs it on
Eclipse Temurin 17 JRE):

```bash
docker build -t ticket-microservice .
docker run -p 8080:8080 ticket-microservice
```

## Honest limits

- **Local only.** There is no deployed demo and no cloud hosting; the service runs on
  `localhost` against a local MySQL database (or the in-memory H2 database on
  the default profile, where data does not survive a restart).
- **No authentication/authorization.** Any client can call any endpoint; the H2 console
  is enabled for development only. Do not expose this as-is.
- **No Docker or Cloud Foundry verification.** The Dockerfile is standard multi-stage
  but its image build was **not** verified in this environment (Docker is not
  installed here); the equivalent steps — `mvn package` and running the jar — were
  verified. No Cloud Foundry deployment exists.
- **Single service.** This is one well-built service with proper layering, not a
  multi-service system; there is no service discovery, config server, or
  distributed tracing.
