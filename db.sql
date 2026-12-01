-- Active: 1796045706141@@127.0.0.1@5432@postgres

CREATE USER store_user WITH PASSWORD ${DB_PASSWORD};
ALTER DATABASE store OWNER TO store_user;
CREATE DATABASE store OWNER store_user;

SELECT rolname FROM pg_roles WHERE rolname = 'store_user';
SELECT datname FROM pg_database WHERE datname = 'store';
SELECT current_user, current_database(), inet_server_port();

SET ROLE store_user;
SET DATABASE ;