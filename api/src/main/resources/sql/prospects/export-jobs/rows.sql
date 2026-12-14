SELECT p.id, p.full_name, p.phone, p.email, p.company, p.line_of_interest, p.status, u.full_name AS owner_name
FROM prospects p JOIN users u ON u.id = p.owner_id
WHERE p.deleted_at IS NULL AND (CAST(:after AS uuid) IS NULL OR p.id > CAST(:after AS uuid))
ORDER BY p.id
LIMIT :size
