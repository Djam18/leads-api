SELECT q.id, q.number, q.line, q.revision, q.validity_until
FROM quotes q WHERE q.prospect_id = :id AND q.status = 'draft'
  AND (:wide OR :assistant OR q.owner_id = :actor)
ORDER BY q.created_at DESC, q.id LIMIT 50
