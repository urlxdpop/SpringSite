-- Active: 1796045706141@@127.0.0.1@5432@store

CREATE USER store_user WITH PASSWORD ${DB_PASSWORD};

SELECT * FROM products;


SELECT id, deleted_at FROM categories WHERE id = 3;

SELECT lower(trim(email)), count(*) FROM users GROUP BY 1 HAVING count(*) > 1;
UPDATE users SET email = lower(trim(email));
CREATE UNIQUE INDEX uq_users_email_lower ON users (lower(email));

CREATE DATABASE store_check;
SELECT to_regclass('public.flyway_schema_history');
DROP INDEX IF EXISTS uq_users_email_lower;

GRANT USAGE, CREATE ON SCHEMA public TO store_user;
DROP DATABASE store_check WITH (FORCE);
CREATE DATABASE store_check OWNER store_user;
SELECT pid, usename, application_name, client_addr
FROM pg_stat_activity
WHERE datname = 'store_check';
SELECT indexname FROM pg_indexes WHERE tablename = 'users';

SELECT * FROM products;
SELECT count(*) FROM addresses WHERE user_id IS NULL;