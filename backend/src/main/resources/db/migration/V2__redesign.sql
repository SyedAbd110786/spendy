-- V2__redesign.sql - SPENDY redesign (uploaded UI design, Dec 2026)
-- Personal expenses + groups with shared expenses and settlements.
-- Removes old-spec features absent from the redesigned product: budgets,
-- the offline sync engine tables, and income tracking.

-- 1. Drop features not present in the new design ---------------------------
DROP TABLE IF EXISTS budgets CASCADE;
DROP TABLE IF EXISTS client_mutations CASCADE;
DROP TABLE IF EXISTS change_log CASCADE;

-- 2. Transactions are pure expenses ----------------------------------------
ALTER TABLE transactions DROP COLUMN IF EXISTS type;
ALTER TABLE transactions DROP CONSTRAINT IF EXISTS transactions_payment_method_check;
ALTER TABLE transactions ADD CONSTRAINT transactions_payment_method_check
    CHECK (payment_method IN ('Cash', 'JazzCash', 'Easypaisa', 'SadaPay', 'Bank Transfer', 'Debit Card', 'Raast'));

-- 3. Student profile --------------------------------------------------------
ALTER TABLE users ADD COLUMN IF NOT EXISTS institution VARCHAR(120) NULL;

-- 4. Groups -----------------------------------------------------------------
CREATE TABLE groups (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id   UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    name       VARCHAR(80) NOT NULL,
    type       VARCHAR(10) NOT NULL CHECK (type IN ('HOSTEL', 'TRIP', 'STUDY', 'OTHER')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_groups_owner ON groups (owner_id);

CREATE TABLE group_members (
    id        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id  UUID NOT NULL REFERENCES groups (id) ON DELETE CASCADE,
    user_id   UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    role      VARCHAR(6) NOT NULL DEFAULT 'MEMBER' CHECK (role IN ('OWNER', 'MEMBER')),
    joined_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_group_members UNIQUE (group_id, user_id)
);
CREATE INDEX ix_group_members_user ON group_members (user_id);

CREATE TABLE group_expenses (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id       UUID NOT NULL REFERENCES groups (id) ON DELETE CASCADE,
    paid_by        UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    amount_paisa   BIGINT NOT NULL CHECK (amount_paisa > 0),
    category       VARCHAR(20) NOT NULL DEFAULT 'Other',
    description    VARCHAR(200) NOT NULL,
    occurred_on    DATE NOT NULL,
    payment_method VARCHAR(20) NOT NULL DEFAULT 'Cash',
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_group_expenses_group ON group_expenses (group_id, occurred_on DESC);

CREATE TABLE settlements (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id     UUID NOT NULL REFERENCES groups (id) ON DELETE CASCADE,
    paid_by      UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    paid_to      UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    amount_paisa BIGINT NOT NULL CHECK (amount_paisa > 0),
    method       VARCHAR(20) NOT NULL DEFAULT 'Cash',
    note         TEXT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_settlements_group ON settlements (group_id);
