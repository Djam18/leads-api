SELECT csv FROM prospect_export_jobs
WHERE id = :id AND requested_by = :actor AND state = 'ready'
  AND finished_at > now() - interval '1 hour'
