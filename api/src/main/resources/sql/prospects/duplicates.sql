SELECT id, full_name, owner_id, assistant_id FROM prospects
WHERE deleted_at IS NULL AND id <> :excluded AND (phone = :phone OR email = :email)
ORDER BY id
