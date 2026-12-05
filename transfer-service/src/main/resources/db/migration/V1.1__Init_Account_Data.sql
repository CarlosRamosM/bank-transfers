INSERT INTO account(cardholder_id, number, amount, created_at)
VALUES (1, '12345600', 70000.00, now()),
       (2, '12345601', 500.00, now()),
       (3, '12345603', 969.94, now()),
       (4, '12345604', 1030.00, now());

INSERT INTO transaction(account_id, beneficiary_id, amount, tax_collected, purpose, created_at)
VALUES ((SELECT id FROM account WHERE number = '12345603'), (SELECT id FROM account WHERE number = '12345604'),
        10.00, 0.02, 'Preloaded daily transfer 1', CURRENT_DATE),
       ((SELECT id FROM account WHERE number = '12345603'), (SELECT id FROM account WHERE number = '12345604'),
        10.00, 0.02, 'Preloaded daily transfer 2', CURRENT_DATE),
       ((SELECT id FROM account WHERE number = '12345603'), (SELECT id FROM account WHERE number = '12345604'),
        10.00, 0.02, 'Preloaded daily transfer 3', CURRENT_DATE);