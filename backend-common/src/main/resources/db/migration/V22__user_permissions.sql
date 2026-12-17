-- What each staff account may do (CR-22). Managers have every permission and need no rows.
CREATE TABLE user_permissions (
    user_id    UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    permission VARCHAR(40) NOT NULL,
    PRIMARY KEY (user_id, permission)
);

-- Existing staff keep exactly what they could do before
INSERT INTO user_permissions (user_id, permission)
SELECT u.id, p.permission
FROM users u
CROSS JOIN (VALUES ('BOOKING_CREATE'), ('ASSET_RESERVE'), ('CUSTOMER_MANAGE')) AS p (permission)
WHERE u.role = 'ROLE_STAFF';
