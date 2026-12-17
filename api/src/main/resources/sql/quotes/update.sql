UPDATE quotes SET validity_until = :validity, revision = revision + 1, updated_at = now()
WHERE id = :quote AND prospect_id = :id AND status = 'draft' AND revision = :revision
  AND (:wide OR :assistant OR owner_id = :actor)
RETURNING id, number, line, revision, validity_until
