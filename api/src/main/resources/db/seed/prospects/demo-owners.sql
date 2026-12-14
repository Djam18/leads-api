SELECT id FROM users WHERE role = 'account_manager' AND is_active AND deleted_at IS NULL
ORDER BY email LIMIT 4
