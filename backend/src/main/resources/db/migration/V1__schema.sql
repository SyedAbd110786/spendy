-- V1__schema.sql - SPENDY v1.1 schema (Blueprint Table 10/10a/11; Decision D1)
-- UUID PKs, amount_paisa BIGINT, client_mutation_id, row_version, deleted_at,
-- composite FKs, partial unique indexes. gen_random_uuid() is core since PG13.

CREATE TABLE users (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email         VARCHAR(255) NOT NULL,
    password_hash TEXT NOT NULL,
    display_name  VARCHAR(80) NOT NULL,
    currency      VARCHAR(3) NOT NULL DEFAULT 'PKR',
    theme         VARCHAR(10) NOT NULL DEFAULT 'system',
    privacy_diagnostics BOOLEAN NOT NULL DEFAULT FALSE,
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX uq_users_email ON users (lower(email));

CREATE TABLE recovery_codes (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    code_hash  TEXT NOT NULL,
    used_at    TIMESTAMPTZ NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_recovery_codes_user ON recovery_codes (user_id);

CREATE TABLE categories (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id            UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    name               VARCHAR(60) NOT NULL,
    type               VARCHAR(7) NOT NULL CHECK (type IN ('EXPENSE', 'INCOME')),
    tile_colour        VARCHAR(9) NOT NULL DEFAULT '#eceff1',
    glyph_colour       VARCHAR(9) NOT NULL DEFAULT '#607078',
    is_active          BOOLEAN NOT NULL DEFAULT TRUE,
    client_mutation_id UUID NULL,
    row_version        BIGINT NOT NULL DEFAULT 1,
    deleted_at         TIMESTAMPTZ NULL,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX uq_categories_user_id_id ON categories (user_id, id);
CREATE UNIQUE INDEX uq_categories_user_name_type_live ON categories (user_id, name, type) WHERE deleted_at IS NULL;
CREATE UNIQUE INDEX uq_categories_user_cmid ON categories (user_id, client_mutation_id) WHERE client_mutation_id IS NOT NULL;

CREATE TABLE transactions (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id            UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    client_mutation_id UUID NOT NULL,
    type               VARCHAR(7) NOT NULL CHECK (type IN ('EXPENSE', 'INCOME')),
    amount_paisa       BIGINT NOT NULL CHECK (amount_paisa > 0),
    category_id        UUID NULL,
    occurred_at        DATE NOT NULL,
    occurred_at_ts     TIMESTAMPTZ NOT NULL,
    payment_method     VARCHAR(20) NOT NULL CHECK (payment_method IN ('Cash', 'Bank Transfer', 'Debit Card', 'Easypaisa', 'JazzCash', 'Raast')),
    description        VARCHAR(200) NOT NULL,
    note               TEXT NULL,
    row_version        BIGINT NOT NULL DEFAULT 1,
    deleted_at         TIMESTAMPTZ NULL,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX uq_transactions_user_id_id ON transactions (user_id, id);
CREATE UNIQUE INDEX uq_transactions_user_cmid ON transactions (user_id, client_mutation_id);
CREATE INDEX ix_tx_user_date_live ON transactions (user_id, occurred_at DESC) WHERE deleted_at IS NULL;
CREATE INDEX ix_tx_user_cat_date ON transactions (user_id, category_id, occurred_at);

CREATE TABLE budgets (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id            UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    category_id        UUID NULL,
    month_start        DATE NOT NULL,
    limit_paisa        BIGINT NOT NULL CHECK (limit_paisa > 0),
    alert_pref         VARCHAR(4) NOT NULL DEFAULT 'HARD' CHECK (alert_pref IN ('SOFT', 'HARD')),
    client_mutation_id UUID NULL,
    row_version        BIGINT NOT NULL DEFAULT 1,
    deleted_at         TIMESTAMPTZ NULL,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    FOREIGN KEY (user_id, category_id) REFERENCES categories (user_id, id)
);
CREATE UNIQUE INDEX uq_budgets_user_id_id ON budgets (user_id, id);
CREATE UNIQUE INDEX uq_budgets_overall_live ON budgets (user_id, month_start) WHERE category_id IS NULL AND deleted_at IS NULL;
CREATE UNIQUE INDEX uq_budgets_cat_live ON budgets (user_id, month_start, category_id) WHERE category_id IS NOT NULL AND deleted_at IS NULL;
CREATE UNIQUE INDEX uq_budgets_user_cmid ON budgets (user_id, client_mutation_id) WHERE client_mutation_id IS NOT NULL;
CREATE INDEX ix_budgets_user_month_live ON budgets (user_id, month_start) WHERE deleted_at IS NULL;

CREATE TABLE refresh_tokens (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id       UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    family_id     UUID NOT NULL,
    token_hash    VARCHAR(64) NOT NULL UNIQUE,
    csrf_hash     VARCHAR(64) NOT NULL,
    device_label  VARCHAR(120) NOT NULL DEFAULT 'Web browser',
    user_agent    VARCHAR(200) NOT NULL DEFAULT '',
    last_used_at  TIMESTAMPTZ NULL,
    expires_at    TIMESTAMPTZ NOT NULL,
    revoked_at    TIMESTAMPTZ NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_refresh_tokens_user ON refresh_tokens (user_id);
CREATE INDEX ix_refresh_tokens_expires ON refresh_tokens (expires_at);

CREATE TABLE client_mutations (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    client_mutation_id  UUID NOT NULL,
    entity              VARCHAR(12) NOT NULL,
    entity_id           UUID NULL,
    op                  VARCHAR(15) NOT NULL,
    outcome             VARCHAR(12) NOT NULL,
    original_row_version BIGINT NULL,
    applied_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX uq_client_mutations_user_cmid ON client_mutations (user_id, client_mutation_id);
CREATE INDEX ix_client_mutations_user_applied ON client_mutations (user_id, applied_at);

CREATE TABLE change_log (
    change_id   BIGSERIAL PRIMARY KEY,
    user_id     UUID NOT NULL,
    entity      VARCHAR(12) NOT NULL,
    entity_id   UUID NOT NULL,
    op          VARCHAR(15) NOT NULL,
    row_version BIGINT NOT NULL,
    changed_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_change_log_user_change ON change_log (user_id, change_id);
