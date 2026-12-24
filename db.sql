-- Active: 1796045706141@@127.0.0.1@5432@store

CREATE USER store_user WITH PASSWORD ${DB_PASSWORD};

SELECT * FROM products;


SELECT id, deleted_at FROM categories WHERE id = 3;