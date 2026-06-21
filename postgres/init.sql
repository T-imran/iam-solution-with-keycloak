-- This script runs once when the postgres container is first created.
-- It only needs to create the Keycloak database. 
-- The 'ums_db' database is automatically created by Docker via environment variables.

CREATE DATABASE keycloak;