ALTER TABLE users
    ADD COLUMN role    varchar(20) NOT NULL DEFAULT 'USER',
    ADD COLUMN enabled boolean     NOT NULL DEFAULT true;

ALTER TABLE users
    ADD CONSTRAINT chk_users_role CHECK (role IN ('USER', 'ADMIN'));