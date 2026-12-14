UPDATE prospect_export_jobs SET state = 'failed', finished_at = now(), lease_id = NULL, failure_code = 'generation_failed'
WHERE state = 'running' AND attempts = 3 AND available_at <= now()
