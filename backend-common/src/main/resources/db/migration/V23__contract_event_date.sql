-- CR-01 (FN-ADM-CONTR-02): the wedding day (or the day rented items are used) and the customer's address.
-- The API requires both for new contracts; older contracts stay NULL.
ALTER TABLE contracts
    ADD COLUMN event_date       DATE,
    ADD COLUMN customer_address VARCHAR(255);
