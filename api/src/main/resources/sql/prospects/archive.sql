UPDATE prospects SET deleted_at = now(), updated_at = now(), version = version + 1 WHERE id = :id
