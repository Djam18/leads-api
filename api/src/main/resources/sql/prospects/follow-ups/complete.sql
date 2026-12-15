UPDATE follow_ups SET done_at = coalesce(done_at, now()) WHERE id = :id AND prospect_id = :prospect
