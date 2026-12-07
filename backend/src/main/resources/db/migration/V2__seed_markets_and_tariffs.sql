-- =============================================================================
-- V2__seed_markets_and_tariffs.sql
-- Global platform ISO-3166 / ISO-4217 African market metadata.
-- =============================================================================

INSERT INTO markets (country_code, country_name, currency, currency_minor_units, dial_prefix, timezone, active)
VALUES
    ('BJ', 'Benin',          'XOF', 0, '+229', 'Africa/Porto-Novo', TRUE),
    ('CI', 'Cote d''Ivoire', 'XOF', 0, '+225', 'Africa/Abidjan',    TRUE),
    ('SN', 'Senegal',        'XOF', 0, '+221', 'Africa/Dakar',      TRUE),
    ('CM', 'Cameroon',       'XAF', 0, '+237', 'Africa/Douala',     TRUE),
    ('GH', 'Ghana',          'GHS', 2, '+233', 'Africa/Accra',      TRUE)
ON CONFLICT (country_code) DO NOTHING;
