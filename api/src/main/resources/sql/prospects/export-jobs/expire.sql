DELETE FROM prospect_export_jobs WHERE finished_at <= now() - interval '1 hour'
