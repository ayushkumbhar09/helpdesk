# Helpdesk: technical design

Employees raise IT tickets. Agents work on them. An AI model suggests a category, a priority and a draft reply, and an agent decides whether to use them.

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

**Known limits:** a role change takes effect at the next login, because the role is inside the token. There is no refresh token.

**Password guessing:** five failed sign-ins for one email from one address block that pair for 15 minutes. The address is part of the key, so a stranger cannot lock the owner out. The counts are in memory, so each running instance keeps its own. A shared store such as Redis would fix that.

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

## AI suggestions

1. An agent asks for a suggestion. The server sends the ticket's title and description to the model, but never names or email addresses.
2. A JSON schema limits the answer to our own categories and priorities. Any other answer is refused.
3. The suggestion is stored as `PENDING`, and the ticket does not change.
4. The agent uses it, edits it or dismisses it. Only then are the category, priority and reply applied.

| Risk | What the design does |
|---|---|
| The model is wrong | An agent decides every time, and the dashboard shows how often suggestions are used |
| A ticket contains instructions for the model | The prompt treats the ticket as information only, the answer can hold just three fields, and a person reviews it |
| The provider is slow or down | Timeouts, a clear message, and no database connection held while waiting |
| Public visitors use up the quota | A daily limit, and a waiting suggestion is reused |

On a free plan, the provider may use what it receives to improve its models, so the demo should hold no real personal data.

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

| Method and path | Who | Purpose |
|---|---|---|
| GET `/categories` | Anyone | List active categories |
| GET `/categories/{id}` | Anyone | One category |
| POST `/auth/register` | Anyone | Create a USER account |
| POST `/auth/login` | Anyone | Get a JWT |
| GET `/users/me` | Signed in | Current user |
| GET `/users/agents` | AGENT, ADMIN | People a ticket can be assigned to |
| GET `/users` | ADMIN | List users |
| PATCH `/users/{id}/role` | ADMIN | Change a role |
| PATCH `/users/{id}/active` | ADMIN | Deactivate or activate an account |
| GET `/categories/all` | ADMIN | All categories, hidden ones included |
| POST `/categories` | ADMIN | Add a category |
| PATCH `/categories/{id}` | ADMIN | Rename or deactivate |
| POST `/tickets` | Signed in | Raise a ticket |
| GET `/tickets?status=&priority=&page=` | Signed in | Paged list, limited by role |
| GET `/tickets/{id}` | Owner, AGENT, ADMIN | Ticket detail |
| PATCH `/tickets/{id}/status` | AGENT, ADMIN (owner may cancel) | Move through the lifecycle |
| PATCH `/tickets/{id}/assignee` | AGENT, ADMIN | Assign |
| GET, POST `/tickets/{id}/comments` | Owner, AGENT, ADMIN | Conversation |
| PATCH `/tickets/{id}/priority` | AGENT, ADMIN | Change the priority |
| GET `/tickets/{id}/history` | AGENT, ADMIN | Status audit trail |
| GET `/dashboard/summary` | AGENT, ADMIN | Counts and average resolution time |
| GET `/tickets/{id}/ai-suggestions` | AGENT, ADMIN | Is AI on, and is a suggestion waiting? |
| POST `/tickets/{id}/ai-suggestions` | AGENT, ADMIN | Ask the model |
| POST `/ai-suggestions/{id}/accept` | AGENT, ADMIN | Apply it, with or without changes |
| POST `/ai-suggestions/{id}/reject` | AGENT, ADMIN | Dismiss it |
