SELECT id, full_name FROM users WHERE is_active AND deleted_at IS NULL AND role = :role
ORDER BY lower(full_name), id
