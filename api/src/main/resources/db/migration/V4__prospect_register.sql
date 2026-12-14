CREATE TABLE prospects (
    id uuid PRIMARY KEY,
    owner_id uuid NOT NULL REFERENCES users (id),
    assistant_id uuid REFERENCES users (id),
    full_name text NOT NULL,
    phone text NOT NULL CHECK (phone ~ '^\+22901[0-9]{8}$'),
    email text CHECK (email = lower(trim(email))),
    company text,
    line_of_interest text NOT NULL CHECK (line_of_interest IN (
        'motor', 'health_individual', 'health_group', 'home', 'business', 'transit', 'liability')),
    status text NOT NULL DEFAULT 'new' CHECK (status IN ('new','contacted','qualified','quoted','won','lost')),
    source text,
    duplicate_override boolean NOT NULL DEFAULT false,
    version integer NOT NULL DEFAULT 0,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    deleted_at timestamptz
);

CREATE INDEX prospects_phone_idx ON prospects (phone) WHERE deleted_at IS NULL;
CREATE INDEX prospects_email_idx ON prospects (email) WHERE deleted_at IS NULL AND email IS NOT NULL;
CREATE INDEX prospects_owner_idx ON prospects (owner_id, updated_at DESC, id) WHERE deleted_at IS NULL;
CREATE INDEX prospects_assistant_idx ON prospects (assistant_id, updated_at DESC, id) WHERE deleted_at IS NULL;
CREATE INDEX prospects_updated_idx ON prospects (updated_at DESC, id) WHERE deleted_at IS NULL;

CREATE TABLE health_details (
    prospect_id uuid PRIMARY KEY REFERENCES prospects (id),
    number_of_beneficiaries integer NOT NULL CHECK (number_of_beneficiaries >= 1),
    number_of_dependants integer NOT NULL CHECK (number_of_dependants >= 0)
);

CREATE TABLE prospect_notes (
    id uuid PRIMARY KEY,
    prospect_id uuid NOT NULL REFERENCES prospects (id),
    author_id uuid NOT NULL REFERENCES users (id),
    note text NOT NULL CHECK (char_length(note) BETWEEN 1 AND 1500),
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX prospect_notes_history_idx ON prospect_notes (prospect_id, created_at DESC, id);
CREATE INDEX audit_prospect_history_idx ON audit_log (target_id, created_at DESC, id)
WHERE target_type = 'prospect';
