CREATE TABLE users (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    full_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(150) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT ck_users_role CHECK (role IN ('USER', 'AGENT', 'ADMIN'))
);

CREATE TABLE categories (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(60)  NOT NULL,
    description VARCHAR(255) NOT NULL,
    active      BOOLEAN      NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    CONSTRAINT uk_categories_name UNIQUE (name)
);

CREATE TABLE tickets (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    title        VARCHAR(150) NOT NULL,
    description  TEXT         NOT NULL,
    status       VARCHAR(20)  NOT NULL,
    priority     VARCHAR(20)  NOT NULL,
    category_id  BIGINT       NOT NULL,
    requester_id BIGINT       NOT NULL,
    assignee_id  BIGINT       NULL,
    created_at   DATETIME(6)  NOT NULL,
    updated_at   DATETIME(6)  NOT NULL,
    resolved_at  DATETIME(6)  NULL,
    version      BIGINT       NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT fk_tickets_category  FOREIGN KEY (category_id)  REFERENCES categories (id),
    CONSTRAINT fk_tickets_requester FOREIGN KEY (requester_id) REFERENCES users (id),
    CONSTRAINT fk_tickets_assignee  FOREIGN KEY (assignee_id)  REFERENCES users (id),
    CONSTRAINT ck_tickets_status CHECK (status IN
        ('OPEN', 'IN_PROGRESS', 'WAITING_ON_USER', 'RESOLVED', 'CLOSED', 'CANCELLED')),
    CONSTRAINT ck_tickets_priority CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL'))
);

-- The agent queue filters by status and sorts by date.
CREATE INDEX ix_tickets_status_created ON tickets (status, created_at);

CREATE TABLE ticket_comments (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    ticket_id     BIGINT      NOT NULL,
    author_id     BIGINT      NOT NULL,
    body          TEXT        NOT NULL,
    internal_note BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at    DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_comments_ticket FOREIGN KEY (ticket_id) REFERENCES tickets (id),
    CONSTRAINT fk_comments_author FOREIGN KEY (author_id) REFERENCES users (id)
);

CREATE TABLE ticket_status_history (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    ticket_id   BIGINT      NOT NULL,
    from_status VARCHAR(20) NULL,
    to_status   VARCHAR(20) NOT NULL,
    changed_by  BIGINT      NOT NULL,
    changed_at  DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_history_ticket FOREIGN KEY (ticket_id)  REFERENCES tickets (id),
    CONSTRAINT fk_history_user   FOREIGN KEY (changed_by) REFERENCES users (id)
);

CREATE TABLE ai_suggestions (
    id                    BIGINT       NOT NULL AUTO_INCREMENT,
    ticket_id             BIGINT       NOT NULL,
    suggested_category_id BIGINT       NULL,
    suggested_priority    VARCHAR(20)  NULL,
    draft_reply           TEXT         NULL,
    model_name            VARCHAR(100) NOT NULL,
    review_status         VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    reviewed_by           BIGINT       NULL,
    reviewed_at           DATETIME(6)  NULL,
    created_at            DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_ai_ticket   FOREIGN KEY (ticket_id)             REFERENCES tickets (id),
    CONSTRAINT fk_ai_category FOREIGN KEY (suggested_category_id) REFERENCES categories (id),
    CONSTRAINT fk_ai_reviewer FOREIGN KEY (reviewed_by)           REFERENCES users (id),
    CONSTRAINT ck_ai_review CHECK (review_status IN ('PENDING', 'ACCEPTED', 'EDITED', 'REJECTED'))
);

INSERT INTO categories (name, description) VALUES
    ('Hardware', 'Laptops, desktops, printers and scanners'),
    ('Software', 'Application errors, installation and licences'),
    ('Network',  'Wi-Fi, VPN, LAN and internet access'),
    ('Access',   'Passwords, accounts and permissions'),
    ('Other',    'Anything that does not fit another category');
