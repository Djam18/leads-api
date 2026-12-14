WITH next_job AS (
    SELECT id FROM prospect_export_jobs
    WHERE state IN ('queued', 'running') AND available_at <= now() AND attempts < 3
    ORDER BY available_at, id LIMIT 1 FOR UPDATE SKIP LOCKED
)
UPDATE prospect_export_jobs j SET state = 'running', attempts = attempts + 1,
    available_at = now() + interval '2 minutes', lease_id = :lease
FROM next_job n WHERE j.id = n.id
RETURNING j.id, j.requested_by, j.attempts
