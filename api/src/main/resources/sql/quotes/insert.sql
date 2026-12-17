INSERT INTO quotes (id, number, prospect_id, owner_id, line, validity_until)
VALUES (:quote, :number, :id, :owner, :line, :validity)
RETURNING id, number, line, revision, validity_until
