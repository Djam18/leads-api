CREATE TABLE follow_ups (
    id uuid PRIMARY KEY,
    prospect_id uuid NOT NULL REFERENCES prospects(id),
    due_at date NOT NULL,
    reason text NOT NULL CHECK (length(trim(reason)) BETWEEN 1 AND 300),
    done_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX follow_ups_prospect_idx ON follow_ups (prospect_id, due_at, id);
CREATE INDEX follow_ups_due_idx ON follow_ups (due_at, id) WHERE done_at IS NULL;
