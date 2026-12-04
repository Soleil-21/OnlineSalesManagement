-- For existing V2 database only. Run as database owner. No records are deleted or modified.
-- sales_app must already exist, must not own the tables, and must not be a superuser.
BEGIN;
ALTER TABLE users ALTER COLUMN role SET DEFAULT 'CUSTOMER';
REVOKE INSERT ON users FROM sales_app;
GRANT INSERT (username,password_hash,full_name,email,shipping_address) ON users TO sales_app;
COMMIT;
