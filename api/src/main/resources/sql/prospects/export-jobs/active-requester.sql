SELECT EXISTS (SELECT 1 FROM users WHERE id = :actor AND role = 'admin' AND is_active AND deleted_at IS NULL)
