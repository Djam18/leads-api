ALTER TABLE users ALTER COLUMN password_hash DROP NOT NULL;
ALTER TABLE users ADD COLUMN activated_at timestamptz;
UPDATE users SET activated_at = created_at;
ALTER TABLE users ALTER COLUMN activated_at SET DEFAULT now();
ALTER TABLE users ADD CONSTRAINT users_activation_consistent CHECK (
    (activated_at IS NOT NULL AND password_hash IS NOT NULL)
    OR (activated_at IS NULL AND password_hash IS NULL AND NOT is_active)
);

CREATE TABLE account_links (
    id uuid PRIMARY KEY,
    user_id uuid NOT NULL REFERENCES users (id),
    purpose text NOT NULL CHECK (purpose IN ('invite', 'reset')),
    digest bytea NOT NULL UNIQUE,
    auth_version bigint NOT NULL,
    expires_at timestamptz NOT NULL,
    used_at timestamptz,
    revoked_at timestamptz
);
CREATE UNIQUE INDEX account_links_current_idx ON account_links (user_id, purpose)
WHERE used_at IS NULL AND revoked_at IS NULL;

CREATE TABLE account_mail (
    link_id uuid PRIMARY KEY REFERENCES account_links (id),
    created_at timestamptz NOT NULL,
    available_at timestamptz NOT NULL,
    attempts smallint NOT NULL DEFAULT 0,
    state text NOT NULL DEFAULT 'queued' CHECK (state IN ('queued', 'sent', 'failed', 'cancelled')),
    lease_id uuid
);
CREATE INDEX account_mail_ready_idx ON account_mail (available_at) WHERE state = 'queued';
