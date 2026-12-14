SELECT id FROM users WHERE id = :id AND is_active AND deleted_at IS NULL AND role = :role FOR SHARE
