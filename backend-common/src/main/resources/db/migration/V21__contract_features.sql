-- Clause 3 of a contract (FN-ADM-CONTR-01): the deliverables agreed when it was created. Packages can be edited since
-- CR-20, so a contract keeps its own copy. Existing contracts get their package's current list.
CREATE TABLE contract_features (
    contract_id UUID         NOT NULL REFERENCES contracts (id) ON DELETE CASCADE,
    position    INTEGER      NOT NULL,
    feature     VARCHAR(255) NOT NULL,
    PRIMARY KEY (contract_id, position)
);

INSERT INTO contract_features (contract_id, position, feature)
SELECT c.id, f.position, f.feature
FROM contracts c
JOIN service_package_features f ON f.package_id = c.service_package_id;
