SELECT p.*, u.full_name AS owner_name, h.number_of_beneficiaries, h.number_of_dependants
FROM prospects p JOIN users u ON u.id = p.owner_id
LEFT JOIN health_details h ON h.prospect_id = p.id
WHERE p.deleted_at IS NULL
