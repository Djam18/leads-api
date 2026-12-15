INSERT INTO follow_ups (id, prospect_id, due_at, reason, done_at)
SELECT md5('acc-demo-follow-up-' || n)::uuid, p.id,
       (now() AT TIME ZONE 'Africa/Porto-Novo')::date + offsets.days,
       offsets.reason, CASE WHEN n = 4 THEN now() END
FROM (VALUES (1,-2,'Confirmer le besoin'), (2,0,'Recontacter le prospect'),
             (3,2,'Vérifier les coordonnées'), (4,-3,'Confirmer la prise de contact')) offsets(n, days, reason)
JOIN prospects p ON p.id = md5('acc-demo-prospect-' || n)::uuid AND p.deleted_at IS NULL
ON CONFLICT (id) DO NOTHING
