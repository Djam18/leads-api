SELECT id, state, requested_at, failure_code, finished_at + interval '1 hour' AS expires_at
FROM prospect_export_jobs
WHERE requested_by = :actor AND (finished_at IS NULL OR finished_at > now() - interval '1 hour')
