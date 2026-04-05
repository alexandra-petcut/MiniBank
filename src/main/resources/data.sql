INSERT INTO accounts (id, owner_name, iban, currency, account_type, balance, created_at)
VALUES (1, 'MiniBank System', 'RO49AAAA1B31007593840000', 'RON', 'CHECKING', 0.00, CURRENT_TIMESTAMP);

ALTER TABLE accounts ALTER COLUMN id RESTART WITH 2;
