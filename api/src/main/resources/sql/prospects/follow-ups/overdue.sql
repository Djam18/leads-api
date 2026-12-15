SELECT f.*, p.full_name, p.owner_id, u.full_name AS owner_name
FROM follow_ups f JOIN prospects p ON p.id = f.prospect_id JOIN users u ON u.id = p.owner_id
WHERE p.deleted_at IS NULL AND f.done_at IS NULL AND f.due_at < :today
  AND (CAST(:owner AS uuid) IS NULL OR p.owner_id = CAST(:owner AS uuid))
ORDER BY u.full_name, p.owner_id, f.due_at, f.id
LIMIT 51 OFFSET :offset
