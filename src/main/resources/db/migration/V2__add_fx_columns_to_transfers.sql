ALTER TABLE transfers
    ADD COLUMN received_amount NUMERIC(19, 4),
    ADD COLUMN target_currency VARCHAR(3),
    ADD COLUMN exchange_rate NUMERIC(19, 6);