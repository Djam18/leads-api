SELECT f.*, p.full_name, p.owner_id, u.full_name AS owner_name
FROM follow_ups f JOIN prospects p ON p.id = f.prospect_id JOIN users u ON u.id = p.owner_id
WHERE f.prospect_id = :prospect ORDER BY f.due_at, f.id
