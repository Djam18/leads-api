UPDATE prospects SET status = :stage, version = version + 1, updated_at = now() WHERE id = :id
