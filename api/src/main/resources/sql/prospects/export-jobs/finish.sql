UPDATE prospect_export_jobs SET state = :state, finished_at = CASE WHEN :state = 'queued' THEN NULL ELSE now() END,
    available_at = now() + attempts * interval '5 seconds', lease_id = NULL, failure_code = :failure, csv = :csv
WHERE id = :id AND lease_id = :lease
