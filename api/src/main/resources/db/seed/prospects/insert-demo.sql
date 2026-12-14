INSERT INTO prospects (id, owner_id, full_name, phone, email, company, line_of_interest, source)
SELECT md5('acc-demo-prospect-' || n)::uuid, :owner,
  (ARRAY['Adèle','Boris','Clara','Diane','Élias','Fanta','Gisèle','Hugo','Inès'])[1 + (n - 1) % 9]
  || ' ' || (ARRAY['Adjovi','Amoussou','Dossou','Gandonou','Hounton','Sossa'])[1 + (n - 1) / 9],
  '+2290199' || lpad(n::text, 6, '0'), 'prospect-demo-' || n || '@acc.test',
  CASE WHEN n % 3 = 0 THEN 'Atelier ' || n ELSE NULL END,
  (ARRAY['motor','home','business','liability','health_group','transit','health_individual'])[1 + (n - 1) % 7],
  (ARRAY['Appel','Recommandation','Accueil'])[1 + (n - 1) % 3]
FROM generate_series(1, 54) AS s(n)
WHERE (n - 1) % :count = :position AND NOT EXISTS (
  SELECT 1 FROM prospects p WHERE p.email = 'prospect-demo-' || n || '@acc.test'
     OR p.phone = '+2290199' || lpad(n::text, 6, '0')
)
ON CONFLICT (id) DO NOTHING
