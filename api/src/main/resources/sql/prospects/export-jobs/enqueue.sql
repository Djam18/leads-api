INSERT INTO prospect_export_jobs (id, requested_by, state)
VALUES (:id, :actor, 'queued')
ON CONFLICT (requested_by) DO UPDATE SET id = excluded.id, state = 'queued',
    requested_at = now(), available_at = now(), finished_at = NULL, attempts = 0,
    failure_code = NULL, csv = NULL
WHERE prospect_export_jobs.state IN ('ready', 'failed')
