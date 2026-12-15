CREATE TABLE quote_number_counters (
    quote_year integer PRIMARY KEY,
    last_number integer NOT NULL CHECK (last_number BETWEEN 1 AND 9999)
);

CREATE TABLE quotes (
    id uuid PRIMARY KEY,
    number text NOT NULL UNIQUE CHECK (number ~ '^QT[0-9]{4}-[0-9]{4}$'),
    prospect_id uuid NOT NULL REFERENCES prospects(id),
    owner_id uuid NOT NULL REFERENCES users(id),
    line text NOT NULL,
    status text NOT NULL DEFAULT 'draft',
    revision integer NOT NULL DEFAULT 1 CHECK (revision >= 1),
    validity_until date NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX quotes_prospect_idx ON quotes (prospect_id, created_at DESC, id);
