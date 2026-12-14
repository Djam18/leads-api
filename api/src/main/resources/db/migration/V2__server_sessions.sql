ALTER TABLE users ADD COLUMN auth_version bigint NOT NULL DEFAULT 0;

CREATE FUNCTION update_auth_version() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF ROW(NEW.password_hash, NEW.role, NEW.is_active, NEW.deleted_at)
        IS DISTINCT FROM ROW(OLD.password_hash, OLD.role, OLD.is_active, OLD.deleted_at) THEN
        NEW.auth_version := OLD.auth_version + 1;
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER users_auth_version
BEFORE UPDATE ON users
FOR EACH ROW EXECUTE FUNCTION update_auth_version();

UPDATE auth_sessions SET revoked_at = now() WHERE revoked_at IS NULL;

CREATE TABLE spring_session (
    primary_id char(36) PRIMARY KEY,
    session_id char(36) NOT NULL UNIQUE,
    creation_time bigint NOT NULL,
    last_access_time bigint NOT NULL,
    max_inactive_interval int NOT NULL,
    expiry_time bigint NOT NULL,
    principal_name varchar(100)
);

CREATE INDEX spring_session_expiry_idx ON spring_session (expiry_time);
CREATE INDEX spring_session_principal_idx ON spring_session (principal_name);

CREATE TABLE spring_session_attributes (
    session_primary_id char(36) NOT NULL REFERENCES spring_session (primary_id) ON DELETE CASCADE,
    attribute_name varchar(200) NOT NULL,
    attribute_bytes bytea NOT NULL,
    PRIMARY KEY (session_primary_id, attribute_name)
);
