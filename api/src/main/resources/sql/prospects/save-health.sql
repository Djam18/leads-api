INSERT INTO health_details (prospect_id, number_of_beneficiaries, number_of_dependants)
VALUES (:id, :beneficiaries, :dependants)
ON CONFLICT (prospect_id) DO UPDATE SET number_of_beneficiaries = excluded.number_of_beneficiaries,
    number_of_dependants = excluded.number_of_dependants
