-- CR-29 (FN-ADM-CONTR-01/02): a whole-percent discount on one line of a contract; 0 = full price.
ALTER TABLE contract_items ADD COLUMN discount_percent INTEGER NOT NULL DEFAULT 0
    CHECK (discount_percent BETWEEN 0 AND 100);
