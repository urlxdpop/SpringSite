-- Active: 1796045706141@@127.0.0.1@5432@store

CREATE USER store_user WITH PASSWORD ${DB_PASSWORD};
ALTER DATABASE store OWNER TO store_user;
CREATE DATABASE store OWNER store_user;

SELECT rolname FROM pg_roles WHERE rolname = 'store_user';
SELECT datname FROM pg_database WHERE datname = 'store';
SELECT current_user, current_database(), inet_server_port();

SELECT table_schema, table_name
FROM information_schema.tables
WHERE table_name ILIKE '%user%';

ALTER TABLE users ADD CONSTRAINT uq_users_email UNIQUE (email);

INSERT INTO categories (name) VALUES ('Category 1');
INSERT INTO products (name, description, price, category_id) 
VALUES ('Product 1', 'Description 1', 10.99, 1);

SELECT * FROM products;

INSERT INTO wishlist (user_id, product_id) VALUES (2, 2);
ALTER TABLE products   ADD COLUMN deleted_at timestamptz;
ALTER TABLE categories ADD COLUMN deleted_at timestamptz;