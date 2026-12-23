# Helpdesk

A web application for managing IT support requests, with role-based access for employees, support agents and administrators.

**Live demo:** https://helpdesk-xi-swart.vercel.app

Choose **Open as an employee** or **Open as a support agent** on the sign-in page. No account is needed. The server sleeps when idle, so the first visit can take up to 30 seconds. API documentation is at [/swagger-ui.html](https://helpdesk-xi-swart.vercel.app/swagger-ui.html).

**Server:** Java 21, Spring Boot 4, Spring Security, Spring Data JPA, MySQL 8, Flyway, JUnit 5, Mockito, OpenAPI

**Client:** React 19, React Router, Vite

**Hosting:** Docker container and static client on Vercel, with TiDB Cloud (MySQL-compatible) as the database

## Features

- Registration and login with JWT, and BCrypt password hashing
- Three roles: user, agent and administrator
- Category management
- Ticket lifecycle with enforced status rules, assignment, priorities and audit history
- Comments, with internal notes that only agents can see
- Agent dashboard: tickets by status, priority and category, unassigned work and average resolution time
- AI suggestions: a category, priority and draft reply that an agent accepts, edits or dismisses
- User management for administrators: roles and account deactivation
- A limit on failed sign-ins
- Responsive React client
- Request validation with consistent JSON errors (RFC 9457)
- Versioned database migrations
- Interactive API documentation
- Automated tests on every push, and automatic deployment

## Architecture

```text
React client -> Security filter -> Controller -> Service -> Repository -> MySQL
```

| Folder | Contents |
|---|---|
| `helpdesk/` | Spring Boot server, with packages split by layer |
| `client/` | React client |
| `docs/` | Technical design |

See the [technical design](docs/DESIGN.md) for the data model, access rules, ticket lifecycle and API.

## Getting started

**Requirements:** JDK 21, MySQL 8 and Node.js 22.12 or later. The Maven wrapper is included.

**1. Create the database**

```sql
CREATE DATABASE helpdesk;
CREATE USER 'helpdesk'@'localhost' IDENTIFIED BY 'helpdesk_local';
GRANT ALL PRIVILEGES ON helpdesk.* TO 'helpdesk'@'localhost';
```

With Docker, run `docker compose up -d` instead.

**2. Start the server**

```bash
cd helpdesk
./mvnw spring-boot:run      # Windows: mvnw.cmd spring-boot:run
```

Flyway creates the tables on the first start. API documentation is at http://localhost:8080/swagger-ui.html.

**3. Start the client** in a second terminal

```bash
cd client
npm install
npm run dev
```

Open http://localhost:5173. API calls are passed to the server on port 8080.

**4. Sign in**

The `local` profile creates an administrator: `admin@helpdesk.local` with password `adminpassword`. To use Swagger UI instead, send these to `POST /api/v1/auth/login` and paste the returned token into **Authorize**.

## Tests

```bash
cd helpdesk
./mvnw test
```

The full application test needs MySQL and runs when `DB_INTEGRATION=true` is set.

```bash
cd client
npm test
```

## Configuration

The `local` profile is the default and is for development only. For any other environment, set:

| Variable | Purpose |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Database connection |
| `JWT_SECRET` | Token signing key, at least 32 characters |
| `APP_ADMIN_EMAIL`, `APP_ADMIN_PASSWORD` | First administrator, created if none exists |
| `AI_API_KEY` | Key for the AI provider. Without it, AI suggestions are switched off |
| `AI_BASE_URL`, `AI_MODEL` | Any provider with an OpenAI-compatible chat API. Default: Google Gemini |
| `AI_DAILY_LIMIT` | AI suggestions allowed in 24 hours. Default: 100 |
| `DEMO_ENABLED` | `false` to leave out the demo accounts and sample tickets |

## Development note

Built with AI assistance (Claude) for design, code and tests.
