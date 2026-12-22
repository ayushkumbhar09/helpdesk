# Helpdesk: technical design

Employees raise IT tickets. Agents work on them. An AI model will suggest a category, a priority and a draft reply, and an agent decides whether to use them.

This document covers the full design. The API table shows what is available today and what is planned.

## Roles

| Action | USER | AGENT | ADMIN |
|---|---|---|---|
| Raise a ticket, cancel own open ticket | Yes | Yes | Yes |
| See tickets | Own only | All | All |
| Comment | Own tickets | All | All |
| Write and read internal notes | No | Yes | Yes |
| Assign, change status or priority | No | Yes | Yes |
| Request and review AI suggestions | No | Yes | Yes |
| Manage users and categories | No | No | Yes |

## Architecture

```text
React client
   |  JSON over HTTP, with a JWT
Security filter   checks the token and role
Controller        receives the request, returns the response
Service           business rules and transactions
Repository        reads and writes data
MySQL
```

- Controllers never call repositories directly.
- Business rules never go in controllers.
- The API returns DTOs, never entities.

## Login and tokens

1. `POST /auth/login` checks the password against its BCrypt hash.
2. The server returns a JWT that is valid for 30 minutes. It holds the user id and role.
3. The client sends it as `Authorization: Bearer <token>` with each request.
4. Spring Security checks the signature and expiry, then applies the rules in `SecurityConfig`.

The client keeps the token in `sessionStorage`, so it ends with the browser tab. A script injected into the page could read it, which is why the client never renders user text as HTML.

**Known limits:** a role change takes effect at the next login, because the role is inside the token. There is no refresh token and no limit on login attempts yet.

## Database

```mermaid
erDiagram
    Users ||--o{ Tickets : raises
    Users |o--o{ Tickets : "is assigned"
    Categories ||--o{ Tickets : groups
    Tickets ||--o{ TicketComments : has
    Users ||--o{ TicketComments : writes
    Tickets ||--o{ TicketStatusHistory : records
    Users ||--o{ TicketStatusHistory : makes
    Tickets ||--o{ AiSuggestions : receives
    Users |o--o{ AiSuggestions : reviews
```

The exact columns are in `V1__create_schema.sql`, and `V2` renames the tables. Both are in `helpdesk/src/main/resources/db/migration`.

Table names use PascalCase and column names use snake_case.

| Decision | Reason |
|---|---|
| Flyway owns the schema, Hibernate only validates | Every change is versioned and reviewed. Nothing alters tables by surprise. |
| Status and priority are VARCHAR with a CHECK | Readable in SQL, and bad values are rejected by the database too. |
| `version` column on tickets | Optimistic locking stops two agents overwriting each other. |
| Separate `TicketStatusHistory` table | Gives an audit trail and lets us measure resolution time. |
| AI output is stored apart from the ticket | The model never changes a ticket directly, and we can measure how often agents accept it. |

## Ticket lifecycle

```mermaid
stateDiagram-v2
    [*] --> OPEN
    OPEN --> IN_PROGRESS
    OPEN --> CANCELLED
    IN_PROGRESS --> WAITING_ON_USER
    IN_PROGRESS --> RESOLVED
    WAITING_ON_USER --> IN_PROGRESS
    WAITING_ON_USER --> RESOLVED
    RESOLVED --> IN_PROGRESS : reopened
    RESOLVED --> CLOSED
    CLOSED --> [*]
    CANCELLED --> [*]
```

Any other move returns `409 Conflict`.

## API

All paths start with `/api/v1`. Errors use the RFC 9457 `ProblemDetail` JSON format.

| Method and path | Who | Purpose | Status |
|---|---|---|---|
| GET `/categories` | Anyone | List active categories | Available |
| GET `/categories/{id}` | Anyone | One category | Available |
| POST `/auth/register` | Anyone | Create a USER account | Available |
| POST `/auth/login` | Anyone | Get a JWT | Available |
| GET `/users/me` | Signed in | Current user | Available |
| GET `/users/agents` | AGENT, ADMIN | People a ticket can be assigned to | Available |
| GET `/users` | ADMIN | List users | Available |
| PATCH `/users/{id}/role` | ADMIN | Change a role | Available |
| POST `/categories` | ADMIN | Add a category | Available |
| PATCH `/categories/{id}` | ADMIN | Rename or deactivate | Available |
| POST `/tickets` | Signed in | Raise a ticket | Available |
| GET `/tickets?status=&priority=&page=` | Signed in | Paged list, limited by role | Available |
| GET `/tickets/{id}` | Owner, AGENT, ADMIN | Ticket detail | Available |
| PATCH `/tickets/{id}/status` | AGENT, ADMIN (owner may cancel) | Move through the lifecycle | Available |
| PATCH `/tickets/{id}/assignee` | AGENT, ADMIN | Assign | Available |
| GET, POST `/tickets/{id}/comments` | Owner, AGENT, ADMIN | Conversation | Available |
| PATCH `/tickets/{id}/priority` | AGENT, ADMIN | Change the priority | Available |
| GET `/tickets/{id}/history` | AGENT, ADMIN | Status audit trail | Available |
| GET `/dashboard/summary` | AGENT, ADMIN | Counts and average resolution time | Available |
| POST `/tickets/{id}/ai-suggestions` | AGENT, ADMIN | Ask the model | Planned |
| PATCH `/ai-suggestions/{id}` | AGENT, ADMIN | Accept, edit or reject | Planned |
