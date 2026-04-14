-- Database initialization script
-- This script creates all required databases for the microservices

-- Create databases
CREATE DATABASE users_db;
CREATE DATABASE center;
CREATE DATABASE budget;
CREATE DATABASE payment;

-- Grant privileges
GRANT ALL PRIVILEGES ON DATABASE users_db TO postgres;
GRANT ALL PRIVILEGES ON DATABASE center TO postgres;
GRANT ALL PRIVILEGES ON DATABASE budget TO postgres;
GRANT ALL PRIVILEGES ON DATABASE payment TO postgres;
