UPDATE prospects SET owner_id = :owner, assistant_id = :assistant, version = version + 1, updated_at = now()
WHERE id = :id
