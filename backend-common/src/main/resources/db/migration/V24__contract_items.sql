-- CR-14 (FN-ADM-CONTR-02): a contract has one line per package. Each line keeps the name and benefits agreed when it was
-- added (clause 3), so it replaces contracts.service_package_id / package_name and contract_features (V21).
CREATE TABLE contract_items (
    contract_id        UUID           NOT NULL REFERENCES contracts (id) ON DELETE CASCADE,
    position           INTEGER        NOT NULL,
    service_package_id UUID REFERENCES service_packages (id),
    package_name       VARCHAR(200)   NOT NULL,
    features           VARCHAR(255)[] NOT NULL,
    unit_price         NUMERIC(15, 0) NOT NULL,
    PRIMARY KEY (contract_id, position)
);
CREATE INDEX idx_contract_items_package ON contract_items (service_package_id);

-- Existing contracts become one line worth their whole total
INSERT INTO contract_items (contract_id, position, service_package_id, package_name, features, unit_price)
SELECT c.id, 0, c.service_package_id, c.package_name,
       ARRAY(SELECT f.feature FROM contract_features f WHERE f.contract_id = c.id ORDER BY f.position),
       c.total_amount
FROM contracts c;

DROP TABLE contract_features;
ALTER TABLE contracts
    DROP COLUMN service_package_id,
    DROP COLUMN package_name;
