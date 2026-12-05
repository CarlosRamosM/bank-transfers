CREATE TABLE IF NOT EXISTS account
(
    id integer NOT NULL AUTO_INCREMENT,
    cardholder_id integer NOT NULL,
    number varchar2(8) NOT NULL,
    amount numeric(20,2) NOT NULL,
    created_at timestamp NOT NULL,
    updated_at timestamp,
    CONSTRAINT account_pkey PRIMARY KEY (id)
);

CREATE INDEX account_number ON account(number);

CREATE TABLE IF NOT EXISTS transaction
(
    id integer NOT NULL AUTO_INCREMENT,
    account_id integer NOT NULL,
    beneficiary_id integer NOT NULL,
    amount numeric(20,2) NOT NULL,
    tax_collected numeric(10,2) NOT NULL,
    purpose text,
    created_at timestamp NOT NULL,
    CONSTRAINT transaction_pkey PRIMARY KEY (id),
    CONSTRAINT transaction_account_fkey FOREIGN KEY (account_id)
        REFERENCES account (id)
        ON UPDATE NO ACTION
        ON DELETE NO ACTION,
    CONSTRAINT transaction_beneficiary_fkey FOREIGN KEY (beneficiary_id)
        REFERENCES account (id)
        ON UPDATE NO ACTION
        ON DELETE NO ACTION
);

CREATE INDEX daily_transfers ON transaction(account_id, created_at);