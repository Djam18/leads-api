CREATE TABLE prospect_export_jobs (
    id uuid PRIMARY KEY,
    requested_by uuid NOT NULL UNIQUE REFERENCES users (id),
    state text NOT NULL CHECK (state IN ('queued', 'running', 'ready', 'failed')),
    requested_at timestamptz NOT NULL DEFAULT now(),
    available_at timestamptz NOT NULL DEFAULT now(),
    finished_at timestamptz,
    attempts integer NOT NULL DEFAULT 0 CHECK (attempts BETWEEN 0 AND 3),
    lease_id uuid,
    failure_code text,
    csv bytea,
    CHECK ((state = 'ready') = (csv IS NOT NULL)),
    CHECK ((state = 'running') = (lease_id IS NOT NULL)),
    CHECK ((state IN ('ready', 'failed')) = (finished_at IS NOT NULL)),
    CHECK (octet_length(csv) <= 8388608)
);

CREATE INDEX prospect_export_claim_idx ON prospect_export_jobs (available_at, id)
WHERE state IN ('queued', 'running');

CREATE INDEX prospect_export_expiry_idx ON prospect_export_jobs (finished_at)
WHERE finished_at IS NOT NULL;
