-- =============================================================================
-- V1__init_schema.sql
-- Multi-Tenant Production PostgreSQL 16 Schema (9 tables, strict composite
-- cross-tenant foreign keys, ISO-4217 currency minor-unit invariants, E.164
-- phone checks, rotating refresh tokens, and tenant-prefixed B-Tree indexes).
-- =============================================================================

CREATE TABLE markets (
    country_code          VARCHAR(2)  PRIMARY KEY,
    country_name          VARCHAR(80) NOT NULL,
    currency              VARCHAR(3)  NOT NULL,
    currency_minor_units  SMALLINT    NOT NULL,
    dial_prefix           VARCHAR(6)  NOT NULL,
    timezone              VARCHAR(50) NOT NULL,
    active                BOOLEAN     NOT NULL DEFAULT TRUE,

    CONSTRAINT chk_markets_country_iso2 CHECK (country_code ~ '^[A-Z]{2}$'),
    CONSTRAINT chk_markets_currency_iso3 CHECK (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT chk_markets_minor_units CHECK (currency_minor_units IN (0, 2)),
    CONSTRAINT chk_markets_dial_prefix CHECK (dial_prefix ~ '^\+[1-9][0-9]{0,4}$'),
    CONSTRAINT uq_markets_country_currency UNIQUE (country_code, currency)
);

CREATE TABLE tenants (
    id                    UUID         PRIMARY KEY,
    slug                  VARCHAR(60)  NOT NULL UNIQUE,
    name                  VARCHAR(120) NOT NULL,
    default_country_code  VARCHAR(2)   NOT NULL REFERENCES markets (country_code) ON DELETE RESTRICT,
    active                BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_tenants_slug CHECK (slug ~ '^[a-z0-9]+(?:-[a-z0-9]+)*$')
);

CREATE TABLE tariff_plans (
    id                        UUID           PRIMARY KEY,
    tenant_id                 UUID           NOT NULL REFERENCES tenants (id) ON DELETE RESTRICT,
    country_code              VARCHAR(2)     NOT NULL REFERENCES markets (country_code) ON DELETE RESTRICT,
    coverage_tier             VARCHAR(20)    NOT NULL,
    plan_version              INTEGER        NOT NULL,
    base_monthly_amount       NUMERIC(14, 2) NOT NULL,
    dependent_monthly_amount  NUMERIC(14, 2) NOT NULL,
    age_band_30_54_factor     NUMERIC(5, 4)  NOT NULL,
    age_band_55_plus_factor   NUMERIC(5, 4)  NOT NULL,
    family_discount_pct       NUMERIC(5, 2)  NOT NULL,
    active                    BOOLEAN        NOT NULL DEFAULT TRUE,
    effective_from            TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_tariff_tier CHECK (coverage_tier IN ('ESSENTIAL', 'BALANCED', 'COMPREHENSIVE')),
    CONSTRAINT chk_tariff_version_positive CHECK (plan_version >= 1),
    CONSTRAINT chk_tariff_base_positive CHECK (base_monthly_amount > 0),
    CONSTRAINT chk_tariff_dependent_non_negative CHECK (dependent_monthly_amount >= 0),
    CONSTRAINT chk_tariff_age_factors CHECK (age_band_30_54_factor >= 1.0000 AND age_band_55_plus_factor >= age_band_30_54_factor),
    CONSTRAINT chk_tariff_family_discount CHECK (family_discount_pct >= 0 AND family_discount_pct <= 50),
    CONSTRAINT uq_tariff_tenant_country_tier_version UNIQUE (tenant_id, country_code, coverage_tier, plan_version),
    CONSTRAINT uq_tariff_id_tenant_country_tier UNIQUE (id, tenant_id, country_code, coverage_tier)
);

CREATE UNIQUE INDEX uq_tariff_plans_active_tenant_market_tier
    ON tariff_plans (tenant_id, country_code, coverage_tier)
    WHERE active = TRUE;

CREATE TABLE advisors (
    id                    UUID         PRIMARY KEY,
    tenant_id             UUID         NOT NULL REFERENCES tenants (id) ON DELETE RESTRICT,
    email                 VARCHAR(180) NOT NULL UNIQUE,
    password_hash         VARCHAR(255) NOT NULL,
    full_name             VARCHAR(120) NOT NULL,
    role                  VARCHAR(20)  NOT NULL,
    primary_country_code  VARCHAR(2)   NOT NULL REFERENCES markets (country_code) ON DELETE RESTRICT,
    active                BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_advisors_email_lowercase CHECK (email = lower(email)),
    CONSTRAINT chk_advisors_role CHECK (role IN ('ADVISOR', 'SUPERVISOR')),
    CONSTRAINT uq_advisors_id_tenant UNIQUE (id, tenant_id)
);

CREATE TABLE refresh_tokens (
    id          UUID        PRIMARY KEY,
    tenant_id   UUID        NOT NULL,
    advisor_id  UUID        NOT NULL,
    token_hash  VARCHAR(64) NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ NOT NULL,
    revoked_at  TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_refresh_hash_sha256 CHECK (char_length(token_hash) = 64),
    CONSTRAINT fk_refresh_advisor_tenant
        FOREIGN KEY (advisor_id, tenant_id)
        REFERENCES advisors (id, tenant_id) ON DELETE CASCADE
);

CREATE TABLE leads (
    id                         UUID           PRIMARY KEY,
    tenant_id                  UUID           NOT NULL REFERENCES tenants (id) ON DELETE RESTRICT,
    tracking_token             VARCHAR(64)    NOT NULL UNIQUE,
    country_code               VARCHAR(2)     NOT NULL,
    tariff_plan_id             UUID           NOT NULL,
    coverage_tier              VARCHAR(20)    NOT NULL,
    currency                   VARCHAR(3)     NOT NULL,
    full_name                  VARCHAR(120)   NOT NULL,
    phone_e164                 VARCHAR(20)    NOT NULL,
    preferred_channel          VARCHAR(20)    NOT NULL,
    email                      VARCHAR(180),
    birth_year                 SMALLINT       NOT NULL,
    dependents_count           SMALLINT       NOT NULL DEFAULT 0,
    estimated_monthly_premium  NUMERIC(14, 2) NOT NULL,
    status                     VARCHAR(20)    NOT NULL DEFAULT 'NEW',
    assigned_advisor_id        UUID,
    assigned_at                TIMESTAMPTZ,
    first_contacted_at         TIMESTAMPTZ,
    next_callback_at           TIMESTAMPTZ,
    notes                      TEXT,
    version                    BIGINT         NOT NULL DEFAULT 0,
    created_at                 TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at                 TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_leads_id_tenant UNIQUE (id, tenant_id),

    -- Composite Cross-Tenant & 3NF Foreign Keys (Zero Cross-Tenant Reference Leak)
    CONSTRAINT fk_leads_market_currency
        FOREIGN KEY (country_code, currency)
        REFERENCES markets (country_code, currency) ON DELETE RESTRICT,
    CONSTRAINT fk_leads_tariff_tenant_country_tier
        FOREIGN KEY (tariff_plan_id, tenant_id, country_code, coverage_tier)
        REFERENCES tariff_plans (id, tenant_id, country_code, coverage_tier) ON DELETE RESTRICT,
    CONSTRAINT fk_leads_assigned_advisor_tenant
        FOREIGN KEY (assigned_advisor_id, tenant_id)
        REFERENCES advisors (id, tenant_id) ON DELETE RESTRICT,

    CONSTRAINT chk_leads_phone_e164 CHECK (phone_e164 ~ '^\+[1-9][0-9]{7,14}$'),
    CONSTRAINT chk_leads_preferred_channel CHECK (preferred_channel IN ('WHATSAPP', 'PHONE_CALL')),
    CONSTRAINT chk_leads_birth_year CHECK (birth_year BETWEEN 1920 AND 2010),
    CONSTRAINT chk_leads_dependents CHECK (dependents_count BETWEEN 0 AND 15),
    CONSTRAINT chk_leads_premium_positive CHECK (estimated_monthly_premium > 0),
    CONSTRAINT chk_leads_zero_decimal_currencies CHECK (
        currency NOT IN ('XOF', 'XAF')
        OR estimated_monthly_premium = trunc(estimated_monthly_premium)
    ),
    CONSTRAINT chk_leads_status CHECK (
        status IN ('NEW', 'ASSIGNED', 'CONTACTED', 'QUALIFIED', 'CONVERTED', 'LOST')
    ),
    CONSTRAINT chk_leads_assignment_consistency CHECK (
        (status = 'NEW' AND assigned_advisor_id IS NULL AND assigned_at IS NULL)
        OR
        (status <> 'NEW' AND assigned_advisor_id IS NOT NULL AND assigned_at IS NOT NULL)
    ),
    CONSTRAINT chk_leads_contacted_consistency CHECK (
        (status IN ('NEW', 'ASSIGNED') AND first_contacted_at IS NULL)
        OR
        (status IN ('CONTACTED', 'QUALIFIED', 'CONVERTED', 'LOST'))
    )
);

CREATE TABLE lead_events (
    id                UUID         PRIMARY KEY,
    tenant_id         UUID         NOT NULL,
    lead_id           UUID         NOT NULL,
    actor_advisor_id  UUID,
    event_type        VARCHAR(30)  NOT NULL,
    previous_status   VARCHAR(20),
    new_status        VARCHAR(20)  NOT NULL,
    note              VARCHAR(500),
    occurred_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_lead_events_lead_tenant
        FOREIGN KEY (lead_id, tenant_id)
        REFERENCES leads (id, tenant_id) ON DELETE CASCADE,
    CONSTRAINT fk_lead_events_actor_tenant
        FOREIGN KEY (actor_advisor_id, tenant_id)
        REFERENCES advisors (id, tenant_id) ON DELETE RESTRICT,
    CONSTRAINT chk_lead_events_type CHECK (
        event_type IN ('CREATED', 'ASSIGNED', 'REASSIGNED', 'STATUS_CHANGED', 'NOTE_ADDED')
    ),
    CONSTRAINT chk_lead_events_new_status CHECK (
        new_status IN ('NEW', 'ASSIGNED', 'CONTACTED', 'QUALIFIED', 'CONVERTED', 'LOST')
    )
);

CREATE TABLE outbox_messages (
    id               UUID         PRIMARY KEY,
    tenant_id        UUID         NOT NULL,
    lead_id          UUID         NOT NULL,
    event_type       VARCHAR(50)  NOT NULL,
    channel          VARCHAR(20)  NOT NULL,
    payload          JSONB        NOT NULL,
    status           VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    attempt_count    SMALLINT     NOT NULL DEFAULT 0,
    next_attempt_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    last_error       VARCHAR(500),
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    processed_at     TIMESTAMPTZ,

    CONSTRAINT fk_outbox_lead_tenant
        FOREIGN KEY (lead_id, tenant_id)
        REFERENCES leads (id, tenant_id) ON DELETE CASCADE,
    CONSTRAINT chk_outbox_channel CHECK (channel IN ('WHATSAPP', 'SMS')),
    CONSTRAINT chk_outbox_status CHECK (status IN ('PENDING', 'SENT', 'FAILED')),
    CONSTRAINT chk_outbox_attempts_non_negative CHECK (attempt_count >= 0)
);

CREATE TABLE idempotency_records (
    tenant_id        UUID         NOT NULL REFERENCES tenants (id) ON DELETE CASCADE,
    idempotency_key  VARCHAR(128) NOT NULL,
    endpoint         VARCHAR(120) NOT NULL,
    request_hash     VARCHAR(64)  NOT NULL,
    response_status  SMALLINT     NOT NULL,
    response_body    JSONB        NOT NULL,
    created_lead_id  UUID,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    expires_at       TIMESTAMPTZ  NOT NULL,

    PRIMARY KEY (tenant_id, idempotency_key),
    CONSTRAINT chk_idempotency_hash_sha256 CHECK (char_length(request_hash) = 64)
);

-- Tenant-Prefixed Composite & Partial B-Tree Indexes
CREATE INDEX idx_advisors_tenant_active
    ON advisors (tenant_id, active, created_at ASC);

CREATE INDEX idx_refresh_tokens_advisor_active
    ON refresh_tokens (advisor_id)
    WHERE revoked_at IS NULL;

CREATE INDEX idx_leads_tenant_country_status_cursor
    ON leads (tenant_id, country_code, status, created_at DESC, id DESC);

CREATE INDEX idx_leads_tenant_status_cursor
    ON leads (tenant_id, status, created_at DESC, id DESC);

CREATE INDEX idx_leads_tenant_all_cursor
    ON leads (tenant_id, created_at DESC, id DESC);

CREATE INDEX idx_leads_tenant_advisor_cursor
    ON leads (tenant_id, assigned_advisor_id, status, updated_at DESC, id DESC)
    WHERE assigned_advisor_id IS NOT NULL;

CREATE INDEX idx_leads_tenant_callbacks_due
    ON leads (tenant_id, next_callback_at ASC)
    WHERE next_callback_at IS NOT NULL;

CREATE INDEX idx_leads_tenant_phone_recent
    ON leads (tenant_id, phone_e164, created_at DESC);

CREATE INDEX idx_lead_events_tenant_lead_occurred
    ON lead_events (tenant_id, lead_id, occurred_at ASC, id ASC);

CREATE INDEX idx_outbox_pending_due
    ON outbox_messages (next_attempt_at ASC)
    WHERE status = 'PENDING';

CREATE INDEX idx_outbox_tenant_status
    ON outbox_messages (tenant_id, status, created_at DESC);

CREATE INDEX idx_idempotency_expires_at
    ON idempotency_records (expires_at);
