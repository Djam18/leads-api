SELECT event.type, u.full_name, event.note, event.at
FROM (
    SELECT action AS type, actor_id AS actor, new_value ->> 'reason' AS note,
           created_at AS at, 0 AS category, id::text AS event_id
    FROM audit_log WHERE target_type = 'prospect' AND target_id = :id
    UNION ALL
    SELECT 'prospect.note', author_id, note, created_at, 1, id::text
    FROM prospect_notes WHERE prospect_id = :id
) event LEFT JOIN users u ON u.id = event.actor
ORDER BY event.at DESC, event.category DESC, event.event_id DESC LIMIT 100
