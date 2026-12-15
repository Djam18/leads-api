INSERT INTO quote_number_counters (quote_year, last_number) VALUES (:year, 1)
ON CONFLICT (quote_year) DO UPDATE SET last_number = quote_number_counters.last_number + 1
WHERE quote_number_counters.last_number < 9999
RETURNING last_number
